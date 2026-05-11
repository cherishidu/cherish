package com.childcare.voice.dao;

import com.childcare.voice.entity.MaterialUpload;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 材料上传 Repository
 */
@Repository
public interface IMaterialUploadRepository extends JpaRepository<MaterialUpload, Long> {

    /**
     * 根据用户ID查询上传记录
     */
    List<MaterialUpload> findByUploaderIdOrderByUploadTimeDesc(Long uploaderId);

    /**
     * 根据资料编号查询
     */
    Optional<MaterialUpload> findByMaterialNo(String materialNo);
}
