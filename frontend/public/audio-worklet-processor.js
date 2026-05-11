// audio-worklet-processor.js
class AudioRecorderProcessor extends AudioWorkletProcessor {
  constructor() {
    super()
    this.isRecording = false
  }

  process(inputs, outputs, parameters) {
    const input = inputs[0]
    if (!input || input.length === 0) return true

    const inputData = input[0] // 第一个通道

    // 检查 isRecording 参数
    if (parameters.isRecording && parameters.isRecording.length > 0) {
      this.isRecording = parameters.isRecording[0] > 0
    }

    if (this.isRecording && inputData) {
      // 将 Float32Array 转换为 Int16Array
      const pcmData = new Int16Array(inputData.length)
      for (let i = 0; i < inputData.length; i++) {
        pcmData[i] = Math.max(-32768, Math.min(32767, inputData[i] * 32768))
      }

      // 发送 PCM 数据到主线程
      this.port.postMessage({
        type: 'audioData',
        pcmData: pcmData.buffer
      }, [pcmData.buffer])
    }

    return true
  }

  static get parameterDescriptors() {
    return [
      {
        name: 'isRecording',
        defaultValue: 0,
        minValue: 0,
        maxValue: 1
      }
    ]
  }
}

registerProcessor('audio-recorder-processor', AudioRecorderProcessor)