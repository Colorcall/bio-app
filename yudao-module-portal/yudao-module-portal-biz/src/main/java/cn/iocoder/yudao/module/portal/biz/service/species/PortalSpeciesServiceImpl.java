package cn.iocoder.yudao.module.portal.biz.service.species;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo.PortalSpeciesPageReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo.PortalSpeciesRespVO;
import cn.iocoder.yudao.module.portal.biz.dal.mysql.species.PortalSpeciesMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;

/**
 * Portal 物种服务实现类
 * 
 * 从Bio模块获取数据并转换格式
 */
@Service
@Slf4j
public class PortalSpeciesServiceImpl implements PortalSpeciesService {

    @Resource
    private PortalSpeciesMapper portalSpeciesMapper;

    @Override
    public PageResult<PortalSpeciesRespVO> getSpeciesPage(PortalSpeciesPageReqVO pageVO) {
        // 查询列表
        List<PortalSpeciesRespVO> list = portalSpeciesMapper.selectPage(pageVO);
        // 查询总数
        Long total = portalSpeciesMapper.selectCount(pageVO);
        // 构建PageResult
        return new PageResult<>(list, total);
    }

    @Override
    public PortalSpeciesRespVO getSpecies(Long id, String type) {
        PortalSpeciesRespVO vo = portalSpeciesMapper.selectById(id, type);
        if (vo != null) {
            // 组装额外图片列表（带中文标签）
            vo.setAdditionalImages(buildImageList(id, type));
        }
        return vo;
    }

    @Override
    public PageResult<PortalSpeciesRespVO> getSpeciesByCategory(String category, PortalSpeciesPageReqVO pageVO) {
        pageVO.setCategory(category);
        // 查询列表
        List<PortalSpeciesRespVO> list = portalSpeciesMapper.selectPageByCategory(pageVO);
        // 查询总数
        Long total = portalSpeciesMapper.selectCountByCategory(pageVO);
        // 构建PageResult
        return new PageResult<>(list, total);
    }

    @Override
    public PageResult<PortalSpeciesRespVO> getFeaturedSpecies(Integer limit) {
        // 获取推荐的物种（displayed=1且有图片的）
        List<PortalSpeciesRespVO> list = portalSpeciesMapper.selectFeaturedSpecies(limit);
        // 推荐物种不需要total，直接用list.size()
        return new PageResult<>(list, (long) list.size());
    }


    /**
     * 构建图片列表（带中文标签）
     */
    private List<PortalSpeciesRespVO.ImageInfo> buildImageList(Long id, String type) {
        List<PortalSpeciesRespVO.ImageInfo> imageList = new ArrayList<>();
        
        // 查询图片字段
        Map<String, String> images = portalSpeciesMapper.selectImagesById(id, type);
        if (images == null || images.isEmpty()) {
            return imageList;
        }
        
        if ("plant".equals(type)) {
            // 植物图片标签映射
            addImageIfNotEmpty(imageList, images, "stem_image_url", "茎图片", "stem");
            addImageIfNotEmpty(imageList, images, "flower_image_url", "花图片", "flower");
            addImageIfNotEmpty(imageList, images, "fruit_image_url", "果图片", "fruit");
            addImageIfNotEmpty(imageList, images, "leaf_image_url", "叶图片", "leaf");
            addImageIfNotEmpty(imageList, images, "root_image_url", "根图片", "root");
            addImageIfNotEmpty(imageList, images, "whole_image_url", "全株图片", "whole");
            addImageIfNotEmpty(imageList, images, "community_image_url", "群落图片", "community");
        } else if ("animal".equals(type)) {
            // 动物图片标签映射
            addImageIfNotEmpty(imageList, images, "appearance_image_url", "外观图片", "appearance");
            addImageIfNotEmpty(imageList, images, "head_image_url", "头部图片", "head");
            addImageIfNotEmpty(imageList, images, "body_image_url", "身体图片", "body");
            addImageIfNotEmpty(imageList, images, "habitat_image_url", "栖息地图片", "habitat");
            addImageIfNotEmpty(imageList, images, "limps_image_url", "四肢图片", "limbs");
            addImageIfNotEmpty(imageList, images, "tail_image_url", "尾部图片", "tail");
        } else if ("fungi".equals(type)) {
            // 真菌图片
            addImageIfNotEmpty(imageList, images, "image_url", "菌根图片", "fungi");
        }
        
        return imageList;
    }

    /**
     * 添加图片到列表（如果URL不为空）
     * 支持逗号分隔的多图片URL，每张图片都会单独添加
     */
    private void addImageIfNotEmpty(List<PortalSpeciesRespVO.ImageInfo> list, Map<String, String> images, 
                                     String field, String label, String type) {
        String urlField = images.get(field);
        if (StrUtil.isNotBlank(urlField) && !urlField.trim().isEmpty()) {
            // 支持逗号分隔的多图片URL
            String[] urls = urlField.split(",");
            for (int i = 0; i < urls.length; i++) {
                String url = urls[i].trim();
                if (StrUtil.isNotBlank(url)) {
                    // 如果有多张图片，标签加上序号
                    String displayLabel = urls.length > 1 ? label + (i + 1) : label;
                    list.add(new PortalSpeciesRespVO.ImageInfo(url, displayLabel, type));
                }
            }
        }
    }
}
