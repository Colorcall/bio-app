package cn.iocoder.yudao.framework.excel.core.util;

import cn.iocoder.yudao.framework.common.util.http.HttpUtils;
import cn.iocoder.yudao.framework.excel.core.convert.LocalDateConvert;
import cn.iocoder.yudao.framework.excel.core.convert.LocalDateTimeConvert;
import cn.iocoder.yudao.framework.excel.core.convert.LocalTimeConvert;
import cn.iocoder.yudao.framework.excel.core.handler.SelectSheetWriteHandler;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.converters.longconverter.LongStringConverter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * Excel 工具类
 *
 * @author 芋道源码
 */
public class ExcelUtils {

    public static class SheetWriteData {

        private final String sheetName;

        private final Class<?> head;

        private final List<?> data;

        public SheetWriteData(String sheetName, Class<?> head, List<?> data) {
            this.sheetName = sheetName;
            this.head = head;
            this.data = data;
        }

        public String getSheetName() {
            return sheetName;
        }

        public Class<?> getHead() {
            return head;
        }

        public List<?> getData() {
            return data;
        }

    }

    /**
     * 将列表以 Excel 响应给前端
     *
     * @param response  响应
     * @param filename  文件名
     * @param sheetName Excel sheet 名
     * @param head      Excel head 头
     * @param data      数据列表哦
     * @param <T>       泛型，保证 head 和 data 类型的一致性
     * @throws IOException 写入失败的情况
     */
    public static <T> void write(HttpServletResponse response, String filename, String sheetName,
                                 Class<T> head, List<T> data) throws IOException {
        // 输出 Excel
        EasyExcel.write(response.getOutputStream(), head)
                .autoCloseStream(false) // 不要自动关闭，交给 Servlet 自己处理
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy()) // 基于 column 长度，自动适配。最大 255 宽度
                .registerWriteHandler(new SelectSheetWriteHandler(head)) // 基于固定 sheet 实现下拉框
                .registerConverter(new LongStringConverter()) // 避免 Long 类型丢失精度
                .registerConverter(new LocalDateConvert())
                .registerConverter(new LocalTimeConvert())
                .registerConverter(new LocalDateTimeConvert())
                .sheet(sheetName).doWrite(data);
        // 设置 header 和 contentType。写在最后的原因是，避免报错时，响应 contentType 已经被修改了
        response.addHeader("Content-Disposition", "attachment;filename=" + HttpUtils.encodeUtf8(filename));
        response.setContentType("application/vnd.ms-excel;charset=UTF-8");
    }

    public static <T> List<T> read(MultipartFile file, Class<T> head) throws IOException {
        return EasyExcel.read(file.getInputStream(), head, null)
                .autoCloseStream(false)  // 不要自动关闭，交给 Servlet 自己处理
                .registerConverter(new LocalDateConvert())
                .registerConverter(new LocalTimeConvert())
                .registerConverter(new LocalDateTimeConvert())
                .doReadAllSync();
    }

    public static void writeWithSheets(HttpServletResponse response, String filename, List<SheetWriteData> sheets)
            throws IOException {
        ExcelWriter excelWriter = EasyExcel.write(response.getOutputStream())
                .autoCloseStream(false)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .registerConverter(new LongStringConverter())
                .registerConverter(new LocalDateConvert())
                .registerConverter(new LocalTimeConvert())
                .registerConverter(new LocalDateTimeConvert())
                .build();
        try {
            for (int i = 0; i < sheets.size(); i++) {
                SheetWriteData sheet = sheets.get(i);
                WriteSheet writeSheet = EasyExcel.writerSheet(i, sheet.getSheetName())
                        .head(sheet.getHead())
                        .build();
                excelWriter.write(sheet.getData(), writeSheet);
            }
        } finally {
            excelWriter.finish();
        }
        response.addHeader("Content-Disposition", "attachment;filename=" + HttpUtils.encodeUtf8(filename));
        response.setContentType("application/vnd.ms-excel;charset=UTF-8");
    }

}
