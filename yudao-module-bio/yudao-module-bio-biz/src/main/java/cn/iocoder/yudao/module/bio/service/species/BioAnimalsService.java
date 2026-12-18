package cn.iocoder.yudao.module.bio.service.species;

import cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesCatalogFacetVO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsUpdateReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioAnimalsDO;

import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BatchImageUploadResultVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 动物信息 Service 接口
 */
public interface BioAnimalsService {

    /**
     * 创建动物信息
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createAnimals(BioAnimalsCreateReqVO createReqVO);

    /**
     * 更新动物信息
     *
     * @param updateReqVO 更新信息
     */
    void updateAnimals(BioAnimalsUpdateReqVO updateReqVO);

    /**
     * 删除动物信息
     *
     * @param id 编号
     */
    void deleteAnimals(Long id);

    /**
     * 获得动物信息
     *
     * @param id 编号
     * @return 动物信息
     */
    BioAnimalsDO getAnimals(Long id);

    /**
     * 获得动物信息列表
     *
     * @param ids 编号
     * @return 动物信息列表
     */
    List<BioAnimalsDO> getAnimalsList(Collection<Long> ids);

    /**
     * 获得动物信息分页
     *
     * @param pageReqVO 分页查询
     * @return 动物信息分页
     */
    PageResult<BioAnimalsDO> getAnimalsPage(BioAnimalsPageReqVO pageReqVO);

    List<SpeciesCatalogFacetVO> getAnimalsFacets(BioAnimalsPageReqVO req);

    /**
     * 获得动物信息列表, 用于 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 动物信息列表
     */
    List<BioAnimalsDO> getAnimalsList(BioAnimalsExportReqVO exportReqVO);

    /**
     * 更新动物显示状态
     *
     * @param id        编号
     * @param displayed 显示状态
     */
    void updateAnimalsDisplayStatus(Long id, Boolean displayed);

    /**
     * 导入动物数据
     *
     * @param dataList 数据列表
     * @return 导入结果，包含成功、跳过、失败的详细信息
     */
    cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO importAnimals(
            List<Map<String, Object>> dataList);

    /**
     * 获得动物信息列表，包含分类层级信息，用于自定义 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 动物信息列表
     */
    List<BioAnimalsDO> getAnimalsExportList(BioAnimalsExportReqVO exportReqVO);

    /**
     * 批量上传动物图片
     *
     * @param zipFile ZIP文件
     * @return 上传结果
     */
    BatchImageUploadResultVO batchUploadImages(MultipartFile zipFile);

    /**
     * 批量上传动物视频
     *
     * @param zipFile ZIP文件
     * @return 上传结果
     */
    BatchImageUploadResultVO batchUploadVideos(MultipartFile zipFile);
}
