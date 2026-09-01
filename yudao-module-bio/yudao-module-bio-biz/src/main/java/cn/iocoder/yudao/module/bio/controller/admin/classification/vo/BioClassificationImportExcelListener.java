package cn.iocoder.yudao.module.bio.controller.admin.classification.vo;

import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.classification.BioClassificationDO;
import cn.iocoder.yudao.module.bio.service.classification.BioClassificationService;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 生物分类信息的 Excel 导入监听器
 */
@Slf4j
public class BioClassificationImportExcelListener extends AnalysisEventListener<BioClassificationImportVO> {

    /**
     * 默认每次处理的条数
     */
    private static final int BATCH_COUNT = 100;

    /**
     * 缓存的数据列表
     */
    private List<BioClassificationImportVO> cachedDataList = new ArrayList<>(BATCH_COUNT);

    /**
     * 分类信息服务
     */
    private final BioClassificationService classificationService;

    /**
     * 导入参数
     */
    private final BioClassificationImportReqVO importReqVO;

    /**
     * 导入结果
     */
    private final BioClassificationImportRespVO importResp;

    public BioClassificationImportExcelListener(BioClassificationService classificationService, BioClassificationImportReqVO importReqVO) {
        this.classificationService = classificationService;
        this.importReqVO = importReqVO;
        this.importResp = new BioClassificationImportRespVO().setCreateClassifications(0).setUpdateClassifications(0).setFailureClassifications(0);
    }

    @Override
    public void invoke(BioClassificationImportVO data, AnalysisContext context) {
        cachedDataList.add(data);
        // 达到BATCH_COUNT，需要去处理一次数据，防止数据几万条，内存爆掉
        if (cachedDataList.size() >= BATCH_COUNT) {
            processData();
            // 清理缓存
            cachedDataList = new ArrayList<>(BATCH_COUNT);
        }
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        processData();
    }

    private void processData() {
        if (cachedDataList.isEmpty()) {
            return;
        }
        
        // 批量导入
        List<BioClassificationDO> classifications = new ArrayList<>(cachedDataList.size());
        for (BioClassificationImportVO item : cachedDataList) {
            BioClassificationDO classification = new BioClassificationDO();
            // 基础信息
            classification.setName(item.getName());
            classification.setType(item.getType());
            classification.setPhylum(item.getPhylum());
            classification.setClazz(item.getClazz());
            classification.setOrderName(item.getOrder());
            classification.setFamily(item.getFamily());
            classification.setGenus(item.getGenus());
            classification.setLatin(item.getLatin());
            classification.setSort(item.getSort() != null ? item.getSort() : 0);
            classification.setStatus(0); // 默认启用状态
            
            // TODO: 根据父分类名称查找父分类ID
            // 暂时设置为根节点
            classification.setParentId(0L);
            
            classifications.add(classification);
        }
        
        try {
            int successCount = classificationService.importClassification(classifications);
            importResp.setCreateClassifications(importResp.getCreateClassifications() + successCount);
            importResp.setFailureClassifications(importResp.getFailureClassifications() + (cachedDataList.size() - successCount));
        } catch (Exception e) {
            log.error("导入生物分类数据失败", e);
            importResp.setFailureClassifications(importResp.getFailureClassifications() + cachedDataList.size());
        }
    }

    public BioClassificationImportRespVO getImportResp() {
        return importResp;
    }
}
