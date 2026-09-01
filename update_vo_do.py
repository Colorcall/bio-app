import os
import glob
import re

base_dir = r'c:\Users\dyy\Desktop\bio0309\BiodiveristySystem\yudao-module-animal\yudao-module-animal-biz\src\main\java\cn\iocoder\yudao\module\animal'

targets = [
    'dal/dataobject/Amphibmonitor/*DO.java',
    'dal/dataobject/Reptilemonitor/*DO.java',
    'controller/admin/Amphibmonitor/vo/*VO.java',
    'controller/admin/Reptilemonitor/vo/*VO.java',
]

for target in targets:
    for file in glob.glob(os.path.join(base_dir, target)):
        filename = os.path.basename(file)
        if 'SurveyEvent' in filename and 'SaveReqVO' not in filename and 'RespVO' not in filename:
            continue
            
        with open(file, 'r', encoding='utf-8') as f:
            content = f.read()
            
        if 'private String remarkMedia;' in content:
            continue
            
        modified = False
        if 'DO.java' in filename and 'SurveyEvent' not in filename:
            content = content.replace(
                'private String notes;',
                'private String notes;\n    /**\n     * 备注附件\n     */\n    private String remarkMedia;'
            )
            modified = True
            
        elif 'ImportExcelVO.java' in filename and 'SurveyEvent' not in filename:
            # Match the entire property block including annotations
            content = re.sub(
                r'(@ExcelProperty\([^)]+\)\s+private String notes;)',
                r'\1\n\n    @ExcelProperty("备注附件")\n    private String remarkMedia;',
                content
            )
            modified = True

        elif 'ExportExcelVO.java' in filename and 'SurveyEvent' not in filename:
            content = re.sub(
                r'(@ExcelProperty\([^)]+\)\s+private String notes;)',
                r'\1\n\n    @ExcelProperty("备注附件")\n    private String remarkMedia;',
                content
            )
            modified = True
            
        if modified:
            with open(file, 'w', encoding='utf-8') as f:
                f.write(content)
            print('Modified:', file)
