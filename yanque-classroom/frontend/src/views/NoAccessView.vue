<script setup lang="ts">
import { ArrowRight, LockKeyhole, ShieldAlert } from 'lucide-vue-next'
</script>

<template>
  <div class="coming-page page-enter">
    <section class="coming-hero no-access-hero">
      <div class="coming-hero__copy">
        <div class="phase-chip is-planned"><ShieldAlert :size="15" /> ACCESS NOT ASSIGNED</div>
        <p class="eyebrow">ROLE BASED ACCESS CONTROL</p>
        <h2>暂未分配后台目录</h2>
        <p>当前账号没有可访问的菜单权限，请联系管理员分配角色或补充角色权限。</p>
      </div>
      <div class="coming-glyph"><LockKeyhole :size="52" :stroke-width="1.3" /><span>限</span></div>
    </section>
    <div class="coming-note"><span>处理方式</span><p>在“角色管理”给角色勾选菜单权限，再到“用户管理”把该角色分配给用户。</p><ArrowRight :size="20" /></div>
  </div>
</template>
