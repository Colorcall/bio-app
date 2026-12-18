package cn.iocoder.yudao.server.appsubmission.service;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileConfigDO;
import cn.iocoder.yudao.module.infra.dal.dataobject.file.FileDO;
import cn.iocoder.yudao.module.infra.dal.mysql.file.FileMapper;
import cn.iocoder.yudao.module.infra.service.file.FileConfigService;
import cn.iocoder.yudao.module.infra.service.file.FileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

import static cn.iocoder.yudao.server.appsubmission.service.SpeciesCatalog.invalid;

/** Bind uploaded photos to the logged-in account. Never copy a mobile-provided URL into a catalog row. */
@Component
public class SpeciesPhotos {
    private static final int MAX_BYTES = 10 * 1024 * 1024;
    @Resource private FileService files;
    @Resource private FileMapper mapper;
    @Resource private FileConfigService configs;

    private String name(SpeciesCatalog.Kind kind, String extension) {
        return "species-" + TenantContextHolder.getRequiredTenantId() + "-" + kind.name() + "." + extension;
    }

    public String upload(SpeciesCatalog.Kind kind, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES)
            throw invalid("单张图片需小于或等于 10 MB。");
        byte[] bytes = file.getBytes();
        String extension = imageExtension(bytes);
        return files.createFile(name(kind, extension), null, bytes);
    }

    static String imageExtension(byte[] bytes) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalid("仅支持有效的 JPG 或 PNG 图片。");
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!format.equals("jpeg") && !format.equals("png")) throw invalid("请使用 JPG 或 PNG 图片。");
                reader.setInput(input, true, true);
                long width = reader.getWidth(0), height = reader.getHeight(0);
                if (width * height > 50_000_000L) throw invalid("图片尺寸过大，请压缩后重试。");
                // A small decoded preview also rejects truncated headers without allocating the full bitmap.
                javax.imageio.ImageReadParam param = reader.getDefaultReadParam();
                int sample = Math.max(1, (int) (Math.max(width, height) / 512));
                param.setSourceSubsampling(sample, sample, 0, 0);
                reader.read(0, param);
                return format.equals("jpeg") ? "jpg" : "png";
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException ex) {
            throw invalid("图片损坏或格式不支持，请重新选择。");
        }
    }

    String resolve(SpeciesCatalog.Kind kind, long submitter, String reference) {
        String path = reference.substring(reference.lastIndexOf('/') + 1);
        if (!path.matches("[0-9a-f]{64}\\.(jpg|png)") || !reference.matches("https?://[^\\s,?#]+"))
            throw invalid("图片尚未上传或地址无效，请重新选择。");
        String ext = path.substring(65);
        List<FileDO> rows = mapper.selectList(new LambdaQueryWrapper<FileDO>()
                .eq(FileDO::getCreator, Long.toString(submitter)).eq(FileDO::getPath, path)
                .eq(FileDO::getName, name(kind, ext)).eq(FileDO::getType, "jpg".equals(ext) ? "image/jpeg" : "image/png")
                .gt(FileDO::getSize, 0).le(FileDO::getSize, MAX_BYTES).orderByDesc(FileDO::getId).last("LIMIT 1"));
        if (rows.isEmpty()) throw invalid("图片已失效或不属于提交账号，请重新上传。");
        FileDO row = rows.get(0);
        FileConfigDO config = configs.getFileConfig(row.getConfigId());
        if (config == null || config.getConfig() == null) throw invalid("图片存储配置不可用。");
        String domain = (String) new BeanWrapperImpl(config.getConfig()).getPropertyValue("domain");
        String url = row.getUrl();
        String download = "/admin-api/infra/file/" + row.getConfigId() + "/get/" + path;
        if (domain == null || !domain.matches("https?://[^\\s,?#]+") ||
                !(url.equals(domain + download) || url.equals(domain + "/" + path)))
            throw invalid("图片与存储位置不符，请重新上传。");
        // A local preview can expose the same file under a different loopback port.
        if (!reference.equals(url) && !(loopback(domain) && loopback(reference) && reference.endsWith(download)))
            throw invalid("请使用本次上传返回的图片地址。");
        return url;
    }

    private static boolean loopback(String url) {
        try {
            String host = URI.create(url).getHost();
            return "127.0.0.1".equals(host) || "localhost".equals(host);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
