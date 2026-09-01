import os
import glob
import re

base_paths = [
    r'c:\Users\dyy\Desktop\bio0309\BiodiveristySystem\yudao-ui\yudao-ui-admin-vue3\src\views\animal\AmphibSurveyEvent\components\*Form.vue',
    r'c:\Users\dyy\Desktop\bio0309\BiodiveristySystem\yudao-ui\yudao-ui-admin-vue3\src\views\animal\ReptileSurveyEvent\components\*Form.vue'
]

# Replacements to apply
sex_replacement = '''<el-select v-model="row.sex" placeholder="请选择性别">
              <el-option label="雌" value="雌" />
              <el-option label="雄" value="雄" />
              <el-option label="未知" value="未知" />
            </el-select>'''

captureType_replacement = '''<el-select v-model="row.captureType" placeholder="请选择">
              <el-option label="初捕" value="初捕" />
              <el-option label="重捕" value="重捕" />
            </el-select>'''

upload_file_str = '''<el-input v-model="row.notes" placeholder="请输入备注" />
            <UploadFile v-model="row.remarkMedia" :file-type="['jpg','jpeg','png','gif','bmp','mp4','avi','mov','wmv']" :file-size="100" />'''

for path in base_paths:
    for file in glob.glob(path):
        with open(file, 'r', encoding='utf-8') as f:
            content = f.read()
            
        # 1. replace sex dropdown
        content = re.sub(
            r'<el-radio-group v-model="row\.sex">[\s\S]*?</el-radio-group>',
            sex_replacement,
            content
        )
        content = re.sub(
            r'<el-select v-model="row\.sex".*?>[\s\S]*?</el-select>',
            sex_replacement,
            content
        )

        # 2. replace behaviorType dictionary placeholder with input
        # <el-select v-model="row.behaviorType" placeholder="请选择行为类型">
        #      <el-option label="请选择字典生成" value="" />
        # </el-select>
        behavior_replacement = '<el-input v-model="row.behaviorType" placeholder="请输入行为类型" />'
        content = re.sub(
            r'<el-select v-model="row\.behaviorType"[\s\S]*?</el-select>',
            behavior_replacement,
            content
        )

        # 3. replace habitatType
        habitat_replacement = '<el-input v-model="row.habitatType" placeholder="请输入生境类型" />'
        content = re.sub(
            r'<el-select v-model="row\.habitatType"[\s\S]*?</el-select>',
            habitat_replacement,
            content
        )

        # 4. replace captureType
        content = re.sub(
            r'<el-select v-model="row\.captureType"[\s\S]*?</el-select>',
            captureType_replacement,
            content
        )

        # 5. add UploadFile to notes
        content = content.replace(
            '<el-input v-model="row.notes" placeholder="请输入备注" />',
            upload_file_str
        )

        # 6. Add remarkMedia to handleAdd
        if 'notes: undefined' in content and 'remarkMedia:' not in content:
            content = content.replace(
                'notes: undefined',
                "notes: undefined,\n    remarkMedia: ''"
            )

        # 7. Add remarkMedia initialization in watch
        # res or formData.value
        # 匹配: formData.value = await SurveyEventApi.getObsGeneralAListByEventId(val)
        # 将其替换为:
        # const res = await SurveyEventApi.getObsGeneralAListByEventId(val)
        # res.forEach(item => { item.remarkMedia = item.remarkMedia || '' })
        # formData.value = res
        match = re.search(r'formData\.value = (await SurveyEventApi\.get[a-zA-Z0-9]+ListByEventId\(val\))', content)
        if match:
            api_call = match.group(1)
            new_code = f"const res = {api_call}\n      res.forEach(item => {{ item.remarkMedia = item.remarkMedia || '' }})\n      formData.value = res"
            content = content.replace(match.group(0), new_code)

        with open(file, 'w', encoding='utf-8') as f:
            f.write(content)
        print('Updated form:', file)
