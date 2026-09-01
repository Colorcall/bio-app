package cn.iocoder.yudao.module.bio.service.image;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class ImageThumbnailService {

    public enum ThumbnailSize { LIST, THUMBNAIL, MEDIUM, LARGE }

    public String getThumbnailUrl(String url, ThumbnailSize size) {
        if (url == null || url.isEmpty()) return null;
        
        int[] dim = getDimensions(size);
        
        if (url.contains("aliyuncs.com")) {
            return url + (url.contains("?") ? "&" : "?") + 
                   "x-oss-process=image/resize,m_fill,w_" + dim[0] + ",h_" + dim[1];
        }
        if (url.contains("qcloud.com")) {
            return url + (url.contains("?") ? "&" : "?") + 
                   "imageMogr2/thumbnail/" + dim[0] + "x" + dim[1];
        }
        return url;
    }

    private int[] getDimensions(ThumbnailSize size) {
        switch (size) {
            case LIST: return new int[]{100, 100};
            case THUMBNAIL: return new int[]{200, 200};
            case MEDIUM: return new int[]{400, 400};
            case LARGE: return new int[]{800, 800};
            default: return new int[]{200, 200};
        }
    }
}
