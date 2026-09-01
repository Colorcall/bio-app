import os
import glob
import re

base_paths = [
    r'c:\Users\dyy\Desktop\bio0309\BiodiveristySystem\yudao-ui\yudao-ui-admin-vue3\src\views\animal\AmphibSurveyEvent\components\*List.vue',
    r'c:\Users\dyy\Desktop\bio0309\BiodiveristySystem\yudao-ui\yudao-ui-admin-vue3\src\views\animal\ReptileSurveyEvent\components\*List.vue'
]

remark_media_col = """      <el-table-column label="备注附件" align="center" prop="remarkMedia" min-width="150">
        <template #default="{ row }">
          <div v-if="row.remarkMedia" class="flex gap-2 flex-wrap justify-center">
            <template v-for="(url, index) in row.remarkMedia.split(',').filter(Boolean)" :key="index">
              <el-image
                v-if="['.jpg', '.jpeg', '.png', '.gif', '.bmp'].some(ext => url.toLowerCase().endsWith(ext))"
                :src="url"
                :preview-src-list="row.remarkMedia.split(',').filter(Boolean)"
                style="width: 40px; height: 40px; border-radius: 4px;"
                fit="cover"
                preview-teleported
              />
              <el-link v-else :href="url" target="_blank" type="primary">查看</el-link>
            </template>
          </div>
        </template>
      </el-table-column>"""

for path in base_paths:
    for file in glob.glob(path):
        with open(file, 'r', encoding='utf-8') as f:
            content = f.read()

        if 'prop="remarkMedia"' in content:
            continue
            
        # find the <el-table-column label="备注" or notes
        # It's usually `prop="notes"` in Amphibian/Reptile List tables
        content = content.replace(
            '<el-table-column label="备注" align="center" prop="notes" min-width="120" />',
            '<el-table-column label="备注" align="center" prop="notes" min-width="120" />\n' + remark_media_col
        )
        content = content.replace(
            '<el-table-column label="备注" align="center" prop="notes" min-width="150" />',
            '<el-table-column label="备注" align="center" prop="notes" min-width="150" />\n' + remark_media_col
        )
        # Also let's fix the dictionaries in List views if they have any <dict-tag> that doesn't work. But mostly it just shows string.

        with open(file, 'w', encoding='utf-8') as f:
            f.write(content)
        print('Updated list:', file)
