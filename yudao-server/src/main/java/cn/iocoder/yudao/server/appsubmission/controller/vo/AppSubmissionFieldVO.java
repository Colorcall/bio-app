package cn.iocoder.yudao.server.appsubmission.controller.vo;

import lombok.Value;
import java.util.List;

@Value
public class AppSubmissionFieldVO {
    String key;
    String label;
    String kind;
    boolean required;
    int maxLength;
    List<AppSubmissionFieldVO> children;
}
