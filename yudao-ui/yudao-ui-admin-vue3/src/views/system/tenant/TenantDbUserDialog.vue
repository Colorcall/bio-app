<template>
  <el-dialog v-model="visible" :title="`租户「${tenantName}」的数据库用户管理`" width="750px" @close="onClose">
    <div v-loading="loading" style="min-height: 100px">
      <el-empty v-if="!loading && users.length === 0" description="暂无数据库用户">
        <el-button type="primary" size="small" @click="$emit('createUser')">去创建</el-button>
      </el-empty>

      <el-table v-else :data="users" border size="small">
        <el-table-column label="用户名" prop="dbUsername" min-width="160">
          <template #default="{ row }">
            <code>{{ row.dbUsername }}</code>
          </template>
        </el-table-column>
        <el-table-column label="密码" min-width="180">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:6px">
              <code v-if="row.showPassword">{{ row.dbPassword || '加载中...' }}</code>
              <code v-else>••••••••</code>
              <el-button link size="small" @click="togglePassword(row)">
                {{ row.showPassword ? '隐藏' : '显示' }}
              </el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="主机" prop="dbHost" width="80" align="center" />
        <el-table-column label="角色/权限" min-width="180">
          <template #default="{ row }">
            <el-select
              v-model="row.selectedRole"
              size="small"
              style="width:100%"
              :disabled="row.updating"
              @change="(val: string) => handleRoleChange(row, val)"
            >
              <el-option
                v-for="role in roleOptions"
                :key="role.value"
                :label="role.label"
                :value="role.value"
              />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="70" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'active' ? 'success' : 'danger'" size="small">
              {{ row.status === 'active' ? '活跃' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" align="center">
          <template #default="{ row }">
            <el-popconfirm
              :title="`确定删除用户 ${row.dbUsername}？将同时删除MySQL用户！`"
              @confirm="handleDelete(row)"
            >
              <template #reference>
                <el-button link type="danger" size="small" :loading="row.deleting">
                  删除
                </el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top:12px;padding:8px 12px;background:var(--el-fill-color-light);border-radius:6px;font-size:12px;color:var(--el-text-color-secondary)">
        <p><b>角色说明：</b></p>
        <p>• <b>只读 (ReadOnly)</b>: 仅 SELECT — 适合数据查询、报表用户</p>
        <p>• <b>读写 (ReadWrite)</b>: SELECT, INSERT, UPDATE, DELETE — 适合普通业务用户</p>
        <p>• <b>管理员 (Admin)</b>: 含 CREATE, DROP, ALTER, INDEX — 适合租户超级管理员</p>
      </div>
    </div>
    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import * as TenantApi from '@/api/system/tenant'

defineOptions({ name: 'TenantDbUserDialog' })

defineEmits(['createUser'])

const visible = ref(false)
const loading = ref(false)
const tenantId = ref(0)
const tenantName = ref('')

interface DbUserRow {
  id: number
  dbUsername: string
  dbPassword: string | null
  dbHost: string
  privileges: string
  status: string
  selectedRole: string
  showPassword: boolean
  updating: boolean
  deleting: boolean
}

const users = ref<DbUserRow[]>([])

const roleOptions = [
  { label: '只读 (ReadOnly)', value: 'SELECT' },
  { label: '读写 (ReadWrite)', value: 'SELECT,INSERT,UPDATE,DELETE' },
  { label: '管理员 (Admin)', value: 'SELECT,INSERT,UPDATE,DELETE,CREATE,DROP,ALTER,INDEX' }
]

const privilegesToRole = (privileges: string): string => {
  const p = privileges?.trim()
  if (!p) return 'SELECT,INSERT,UPDATE,DELETE'
  if (p.includes('CREATE') || p.includes('DROP') || p.includes('ALTER')) {
    return 'SELECT,INSERT,UPDATE,DELETE,CREATE,DROP,ALTER,INDEX'
  }
  if (p.includes('INSERT') || p.includes('UPDATE') || p.includes('DELETE')) {
    return 'SELECT,INSERT,UPDATE,DELETE'
  }
  return 'SELECT'
}

const open = async (id: number, name: string) => {
  tenantId.value = id
  tenantName.value = name
  visible.value = true
  await loadUsers()
}

const loadUsers = async () => {
  loading.value = true
  try {
    const list = await TenantApi.getTenantDbUsers(tenantId.value)
    if (!list || list.length === 0) {
      users.value = []
      return
    }
    users.value = list.map((u: any) => ({
      id: u.id,
      dbUsername: u.dbUsername,
      dbPassword: null,
      dbHost: u.dbHost,
      privileges: u.privileges,
      status: u.status,
      selectedRole: privilegesToRole(u.privileges),
      showPassword: false,
      updating: false,
      deleting: false
    }))
  } catch (error) {
    console.error('加载DB用户列表失败:', error)
    users.value = []
  } finally {
    loading.value = false
  }
}

const togglePassword = async (row: DbUserRow) => {
  if (row.showPassword) {
    row.showPassword = false
    return
  }
  if (!row.dbPassword) {
    try {
      const detail = await TenantApi.getTenantDbUserDetail(tenantId.value, row.id)
      if (detail) {
        row.dbPassword = detail.dbPassword
      }
    } catch {
      ElMessage.error('获取密码失败')
      return
    }
  }
  row.showPassword = true
}

const handleRoleChange = async (row: DbUserRow, newRole: string) => {
  if (newRole === row.privileges) return
  row.updating = true
  try {
    await TenantApi.updateTenantDbUserPrivileges(tenantId.value, row.id, newRole)
    row.privileges = newRole
    ElMessage.success(`用户 ${row.dbUsername} 权限已更新`)
  } catch {
    ElMessage.error('更新权限失败')
    await nextTick()
    row.selectedRole = privilegesToRole(row.privileges)
  } finally {
    row.updating = false
  }
}

const handleDelete = async (row: DbUserRow) => {
  row.deleting = true
  try {
    await TenantApi.deleteTenantDbUser(tenantId.value, row.id)
    ElMessage.success(`用户 ${row.dbUsername} 已删除`)
    users.value = users.value.filter(u => u.id !== row.id)
  } catch {
    ElMessage.error('删除用户失败')
  } finally {
    row.deleting = false
  }
}

const onClose = () => {
  users.value = []
}

defineExpose({ open })
</script>
