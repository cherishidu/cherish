// 使用浏览器 Web Speech API 替代讯飞 IAT
interface RecognizerCallbacks {
  onText: (text: string, isFinal: boolean) => void
  onError: (message: string) => void
  onAudioReady?: (audio: Blob, recognizedText: string) => void
  onStatusChange?: (isRecording: boolean) => void
  onAudioLevel?: (rms: number) => void
}

interface RecognizerOptions {
  enableAudioCapture?: boolean
}

export class XfyunIatRecognizer {
  private stream: MediaStream | null = null
  private audioContext: AudioContext | null = null
  private sourceNode: MediaStreamAudioSourceNode | null = null
  private workletNode: AudioWorkletNode | null = null
  private scriptNode: ScriptProcessorNode | null = null
  private silentGainNode: GainNode | null = null
  private recordedChunks: Int16Array[] = []
  private recognition: any = null
  private isRecordingFlag = false
  private isStopping = false
  private shouldKeepRecognizing = false
  private restartTimer: number | null = null
  private finalTranscript = ''
  private interimTranscript = ''
  private levelEma = 0
  private readonly callbacks: RecognizerCallbacks
  private readonly options: Required<RecognizerOptions>

  constructor(callbacks: RecognizerCallbacks, options?: RecognizerOptions) {
    this.callbacks = callbacks
    this.options = {
      enableAudioCapture: options?.enableAudioCapture ?? false
    }
  }

  async start() {
    if (this.isRecordingFlag) return

    // 请求麦克风权限（用于录音）
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      this.callbacks.onError('当前浏览器不支持麦克风')
      return
    }

    try {
      this.stream = await navigator.mediaDevices.getUserMedia({ audio: true })
      this.isRecordingFlag = true
      this.isStopping = false
      this.shouldKeepRecognizing = true
      this.levelEma = 0
      this.callbacks.onAudioLevel?.(0)
      if (this.options.enableAudioCapture && this.callbacks.onAudioReady) {
        await this.startAudioCapture()
      }
      this.startSpeechRecognition()
      this.callbacks.onStatusChange?.(true)
    } catch (err) {
      this.isRecordingFlag = false
      this.releaseAudioGraph()
      this.stopStream()
      this.callbacks.onAudioLevel?.(0)
      this.callbacks.onError(`无法启动麦克风: ${err}`)
    }
  }

  stop() {
    if (!this.isRecordingFlag) return

    this.isStopping = true
    this.shouldKeepRecognizing = false
    if (this.restartTimer !== null) {
      window.clearTimeout(this.restartTimer)
      this.restartTimer = null
    }

    if (this.interimTranscript && !this.finalTranscript.includes(this.interimTranscript)) {
      this.finalTranscript += this.interimTranscript
      this.interimTranscript = ''
      this.callbacks.onText(this.finalTranscript, true)
    }

    const recognizedText = this.finalTranscript.trim()
    const recordedBlob = this.options.enableAudioCapture ? this.stopAudioCapture() : null
    if (this.recognition) {
      this.recognition.stop()
    }
    this.isRecordingFlag = false
    this.stopStream()
    this.callbacks.onAudioLevel?.(0)
    this.callbacks.onStatusChange?.(false)
    if (recordedBlob) {
      this.callbacks.onAudioReady?.(recordedBlob, recognizedText)
    }
  }

  private async startAudioCapture() {
    if (!this.stream) return
    this.recordedChunks = []
    this.levelEma = 0

    this.audioContext = new AudioContext({ sampleRate: 16000 })
    if (this.audioContext.state === 'suspended') {
      await this.audioContext.resume()
    }

    this.sourceNode = this.audioContext.createMediaStreamSource(this.stream)
    this.silentGainNode = this.audioContext.createGain()
    this.silentGainNode.gain.value = 0
    this.silentGainNode.connect(this.audioContext.destination)

    try {
      await this.audioContext.audioWorklet.addModule('/audio-worklet-processor.js')
      this.workletNode = new AudioWorkletNode(this.audioContext, 'audio-recorder-processor')
      this.workletNode.port.onmessage = (event: MessageEvent) => {
        if (!this.isRecordingFlag) return
        if (event.data?.type === 'audioData' && event.data?.pcmData) {
          const pcmData = new Int16Array(event.data.pcmData)
          this.recordedChunks.push(pcmData)
          this.updateAudioLevelFromInt16(pcmData)
        }
      }
      this.sourceNode.connect(this.workletNode)
      this.workletNode.connect(this.silentGainNode)
      this.setWorkletRecordingState(1)
      return
    } catch (e) {
      console.warn('AudioWorklet 不可用，回退 ScriptProcessor:', e)
    }

    this.scriptNode = this.audioContext.createScriptProcessor(4096, 1, 1)
    this.scriptNode.onaudioprocess = (event: AudioProcessingEvent) => {
      if (!this.isRecordingFlag) return
      const input = event.inputBuffer.getChannelData(0)
      if (!input || input.length === 0) return

      const pcmData = new Int16Array(input.length)
      for (let i = 0; i < input.length; i++) {
        const s = Math.max(-1, Math.min(1, input[i]))
        pcmData[i] = s < 0 ? s * 0x8000 : s * 0x7fff
      }
      this.recordedChunks.push(pcmData)
      this.updateAudioLevelFromFloat32(input)
    }
    this.sourceNode.connect(this.scriptNode)
    this.scriptNode.connect(this.silentGainNode)
  }

  private startSpeechRecognition() {
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition
    if (!SpeechRecognition) {
      this.callbacks.onError('当前浏览器不支持语音识别，请使用 Chrome 或 Edge')
      return
    }
    this.recognition = new SpeechRecognition()
    this.recognition.lang = 'zh-CN'
    this.recognition.continuous = true
    this.recognition.interimResults = true

    // 重置文本
    this.finalTranscript = ''
    this.interimTranscript = ''

    this.recognition.onstart = () => {
      // 可忽略
    }

    this.recognition.onresult = (event: any) => {
      let interim = ''
      let final = ''
      for (let i = 0; i < event.results.length; i++) {
        const transcript = event.results[i][0].transcript
        if (event.results[i].isFinal) {
          final += transcript
        } else {
          interim += transcript
        }
      }
      if (final) {
        this.finalTranscript += final
        this.interimTranscript = ''
        // 回调最终完整的累积文本
        this.callbacks.onText(this.finalTranscript, true)
      } else if (interim !== this.interimTranscript) {
        this.interimTranscript = interim
        // 回调当前累积文本 + 临时文本，isFinal = false
        this.callbacks.onText(this.finalTranscript + interim, false)
      }
    }

    this.recognition.onerror = (event: any) => {
      console.error('语音识别错误:', event.error)
      const code = event?.error || 'unknown'
      if (code === 'no-speech') {
        // no-speech 常见于起始静音，不终止录音，等待后续语音输入。
        return
      }
      this.callbacks.onError(`识别错误: ${code}`)
      this.stop()
    }

    this.recognition.onend = () => {
      if (this.shouldKeepRecognizing && !this.isStopping) {
        this.restartTimer = window.setTimeout(() => {
          this.restartTimer = null
          try {
            this.recognition?.start()
          } catch (_) {
            // 忽略 start 重入异常，等待下一次 onend 再尝试
          }
        }, 250)
      }
    }

    this.recognition.start()
  }

  private stopAudioCapture(): Blob | null {
    this.setWorkletRecordingState(0)

    const pcm = this.mergeChunks()
    this.releaseAudioGraph()

    if (!pcm || pcm.length === 0) {
      this.callbacks.onError('未采集到音频数据，请检查麦克风权限后重试')
      return null
    }

    let maxAbs = 0
    for (let i = 0; i < pcm.length; i++) {
      const abs = Math.abs(pcm[i])
      if (abs > maxAbs) {
        maxAbs = abs
      }
    }
    if (maxAbs === 0) {
      this.callbacks.onError('录到的音频是静音，请确认系统输入设备和页面麦克风权限')
      return null
    }

    const wavBuffer = this.encodeWav(pcm, 16000, 1)
    return new Blob([wavBuffer], { type: 'audio/wav' })
  }

  private mergeChunks(): Int16Array | null {
    if (this.recordedChunks.length === 0) return null
    let totalLength = 0
    for (const chunk of this.recordedChunks) {
      totalLength += chunk.length
    }
    if (totalLength === 0) return null

    const merged = new Int16Array(totalLength)
    let offset = 0
    for (const chunk of this.recordedChunks) {
      merged.set(chunk, offset)
      offset += chunk.length
    }
    return merged
  }

  private releaseAudioGraph() {
    if (this.workletNode) {
      this.workletNode.port.onmessage = null
      this.workletNode.disconnect()
      this.workletNode = null
    }
    if (this.scriptNode) {
      this.scriptNode.onaudioprocess = null
      this.scriptNode.disconnect()
      this.scriptNode = null
    }
    if (this.sourceNode) {
      this.sourceNode.disconnect()
      this.sourceNode = null
    }
    if (this.silentGainNode) {
      this.silentGainNode.disconnect()
      this.silentGainNode = null
    }
    if (this.audioContext) {
      this.audioContext.close().catch(() => undefined)
      this.audioContext = null
    }
    this.recordedChunks = []
    this.levelEma = 0
  }

  private stopStream() {
    if (this.stream) {
      this.stream.getTracks().forEach(track => track.stop())
      this.stream = null
    }
  }

  private updateAudioLevelFromInt16(pcmData: Int16Array) {
    if (!pcmData.length) return
    let sumSquares = 0
    for (let i = 0; i < pcmData.length; i++) {
      const v = pcmData[i] / 32768
      sumSquares += v * v
    }
    this.emitSmoothedLevel(Math.sqrt(sumSquares / pcmData.length))
  }

  private updateAudioLevelFromFloat32(samples: Float32Array) {
    if (!samples.length) return
    let sumSquares = 0
    for (let i = 0; i < samples.length; i++) {
      const v = samples[i]
      sumSquares += v * v
    }
    this.emitSmoothedLevel(Math.sqrt(sumSquares / samples.length))
  }

  private emitSmoothedLevel(rms: number) {
    // 轻微平滑，避免指示条抖动
    this.levelEma = this.levelEma * 0.7 + rms * 0.3
    this.callbacks.onAudioLevel?.(this.levelEma)
  }

  private setWorkletRecordingState(state: 0 | 1) {
    if (!this.workletNode || !this.audioContext) return
    const params = this.workletNode.parameters as unknown as {
      get?: (name: string) => AudioParam | undefined
    }
    params.get?.('isRecording')?.setValueAtTime(state, this.audioContext.currentTime)
  }

  private encodeWav(samples: Int16Array, sampleRate: number, channels: number): ArrayBuffer {
    const bytesPerSample = 2
    const blockAlign = channels * bytesPerSample
    const byteRate = sampleRate * blockAlign
    const dataSize = samples.length * bytesPerSample
    const buffer = new ArrayBuffer(44 + dataSize)
    const view = new DataView(buffer)

    let pos = 0
    const writeString = (s: string) => {
      for (let i = 0; i < s.length; i++) {
        view.setUint8(pos++, s.charCodeAt(i))
      }
    }
    const writeUint16 = (v: number) => {
      view.setUint16(pos, v, true)
      pos += 2
    }
    const writeUint32 = (v: number) => {
      view.setUint32(pos, v, true)
      pos += 4
    }

    writeString('RIFF')
    writeUint32(36 + dataSize)
    writeString('WAVE')
    writeString('fmt ')
    writeUint32(16)
    writeUint16(1)
    writeUint16(channels)
    writeUint32(sampleRate)
    writeUint32(byteRate)
    writeUint16(blockAlign)
    writeUint16(16)
    writeString('data')
    writeUint32(dataSize)

    for (let i = 0; i < samples.length; i++) {
      view.setInt16(pos, samples[i], true)
      pos += 2
    }
    return buffer
  }
}
