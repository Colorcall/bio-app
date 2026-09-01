package cn.iocoder.yudao.module.bio.util;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Excel工具类，用于导入导出Excel
 */
public class ExcelUtils extends cn.iocoder.yudao.framework.excel.core.util.ExcelUtils {

    private static final Logger logger = LoggerFactory.getLogger(ExcelUtils.class);

    private static final String XLS_SUFFIX = ".xls";
    private static final String XLSX_SUFFIX = ".xlsx";

    /**
     * 检查上传的Excel文件是否有效
     *
     * @param file 上传的Excel文件
     * @throws Exception 如果文件无效，则抛出异常
     */
    public static void checkExcelIsValid(MultipartFile file) throws Exception {
        if (file == null) {
            throw new IllegalArgumentException("导入Excel文件不能为空");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || filename.isEmpty()) {
            throw new IllegalArgumentException("导入Excel文件名不能为空");
        }
        
        boolean isExcel = filename.toLowerCase().endsWith(XLS_SUFFIX) || 
                          filename.toLowerCase().endsWith(XLSX_SUFFIX);
        if (!isExcel) {
            throw new IllegalArgumentException("导入文件不是Excel格式");
        }
    }

    /**
     * 解析临时Excel文件
     *
     * @param inputStream Excel文件输入流
     * @param sheetNo     工作表索引
     * @param headRowNum  表头行号
     * @return 数据列表，每行数据以Map形式存储，键是表头，值是单元格值
     * @throws IOException 读取失败抛出异常
     */
    public static List<Map<String, Object>> parseTempExcel(InputStream inputStream, int sheetNo, int headRowNum) throws IOException {
        final List<Map<String, Object>> dataList = new ArrayList<>();
        final List<String> headList = new ArrayList<>();
        
        EasyExcel.read(inputStream).sheet(sheetNo).headRowNumber(headRowNum)
                .registerReadListener(new AnalysisEventListener<Map<Integer, String>>() {
                    @Override
                    public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
                        headMap.forEach((key, value) -> {
                            if (value != null && !value.isEmpty()) {
                                headList.add(value);
                            }
                        });
                    }

                    @Override
                    public void invoke(Map<Integer, String> rowData, AnalysisContext context) {
                        Map<String, Object> dataMap = new HashMap<>();
                        rowData.forEach((key, value) -> {
                            if (key < headList.size()) {
                                dataMap.put(headList.get(key), value);
                            }
                        });
                        dataList.add(dataMap);
                    }

                    @Override
                    public void doAfterAllAnalysed(AnalysisContext context) {
                        logger.info("Excel解析完成，共解析 {} 行数据", dataList.size());
                    }
                }).doRead();
        
        return dataList;
    }
}
