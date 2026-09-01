package cn.iocoder.yudao.module.bio.service.species;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioFungiUpdateReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioFungiDO;

import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BatchImageUploadResultVO;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 真菌信息 Service 接口
 */
public interface BioFungiService {

    /** 创建真菌信息 */
    Long createFungi(@Valid BioFungiCreateReqVO createReqVO);

    /** 更新真菌信息 */
    void updateFungi(@Valid BioFungiUpdateReqVO updateReqVO);

    /** 删除真菌信息 */
    void deleteFungi(Long id);

    /** 获取真菌信息 */
    BioFungiDO getFungi(Long id);

    /** 批量获取真菌信息 */
    List<BioFungiDO> getFungiList(Collection<Long> ids);

    /** 分页查询真菌信息 */
    PageResult<BioFungiDO> getFungiPage(BioFungiPageReqVO pageReqVO);

    /** 列表查询（导出） */
    List<BioFungiDO> getFungiList(BioFungiExportReqVO exportReqVO);

    /** 导入真菌数据 */
    cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO importFungi(
            List<Map<String, Object>> dataList);

    /** 导出包含分类层级信息 */
    List<BioFungiDO> getFungiExportList(BioFungiExportReqVO exportReqVO);

    /** 更新显示状态 */
    void updateFungiDisplayStatus(Long id, Boolean displayed);

    /** 批量上传真菌图片 */
    BatchImageUploadResultVO batchUploadImages(MultipartFile zipFile);
}
