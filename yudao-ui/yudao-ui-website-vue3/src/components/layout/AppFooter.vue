<template>
  <footer class="footer">
    <div class="container">© {{ new Date().getFullYear() }} Nature Reserve · Biodiversity</div>
  </footer>
</template>
<script setup lang="ts"></script>
<style scoped>
.footer {
  border-top: 1px solid #eee;
  background: #fafafa;
  padding: 18px 0;
  color:#666;
  font-size:13px;
}
.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 16px;
  text-align: center;
}
</style>
