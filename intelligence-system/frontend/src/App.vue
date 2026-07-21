<template>
  <div id="app">
    <el-container>
      <el-header class="app-header">
        <div class="header-content">
          <h1>Intelligence System</h1>
          <el-menu mode="horizontal" :default-active="activeMenu" router>
            <el-menu-item index="/extract">情报抽取</el-menu-item>
            <el-menu-item index="/search">情报检索</el-menu-item>
            <el-menu-item index="/graph">知识图谱</el-menu-item>
            <el-menu-item index="/fusion">情报融合</el-menu-item>
            <el-menu-item index="/data">数据管理</el-menu-item>
          </el-menu>
        </div>
      </el-header>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </div>
</template>

<script>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

export default {
  name: 'App',
  setup() {
    const route = useRoute()
    const activeMenu = computed(() => route.path)
    return { activeMenu }
  }
}
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', Arial, sans-serif;
}

.app-header {
  background-color: #409EFF;
  color: white;
  line-height: 60px;
}

.header-content {
  display: flex;
  align-items: center;
  height: 100%;
}

.header-content h1 {
  margin-right: 50px;
  font-size: 24px;
}

.header-content .el-menu {
  flex: 1;
  min-width: 0;
  background-color: transparent;
  border: none;
}

.header-content .el-menu-item {
  color: white !important;
  font-size: 16px;
}

.header-content .el-menu-item:hover {
  background-color: rgba(255, 255, 255, 0.2) !important;
}

.header-content .el-menu-item.is-active {
  background-color: rgba(255, 255, 255, 0.3) !important;
  border-bottom-color: white !important;
}

.el-main {
  padding: 20px;
  background-color: #f5f5f5;
  min-height: calc(100vh - 60px);
}
</style>
