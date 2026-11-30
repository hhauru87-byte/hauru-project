<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import {
  ArrowRight, BookOpen, Braces, Building2, CalendarDays, Cable,
  CircleDashed, ClipboardCheck, GraduationCap, Layers3, NotebookPen, School,
} from 'lucide-vue-next'

const route = useRoute()
const title = computed(() => String(route.meta.title || '校区模块'))
const description = computed(() => String(route.meta.description || '模块目录已就位，等待业务接口接入。'))
const permissionCode = computed(() => String(route.meta.permissionCode || 'campus'))
const planned = computed(() => Boolean(route.meta.planned))

/** 每个校区子模块使用独立图形，方便在占位阶段也能快速区分页面。 */
const iconMap = {
  'campus-management': Building2,
  'course-management': BookOpen,
  'class-management': GraduationCap,
  'schedule-management': CalendarDays,
  'teacher-schedule': School,
  'duty-management': ClipboardCheck,
  'homework-management': NotebookPen,
} as const
const Icon = computed(() => iconMap[route.name as keyof typeof iconMap] || Building2)
</script>

<template>
  <div class="coming-page page-enter">
    <section class="coming-hero campus-coming-hero">
      <div class="coming-hero__copy">
        <div class="phase-chip" :class="{ 'is-planned': planned }"><CircleDashed :size="15" />{{ planned ? 'DAY 4 PLANNED' : 'NAVIGATION READY' }}</div>
        <p class="eyebrow">CAMPUS MODULE / RESERVED</p>
        <h2>{{ title }}</h2>
        <p>{{ description }}</p>
      </div>
      <div class="coming-glyph"><component :is="Icon" :size="52" :stroke-width="1.3" /><span>{{ title.slice(0, 1) }}</span></div>
    </section>
    <section class="roadmap-grid">
      <article><span>01</span><Layers3 :size="22" /><h3>目录与路由已生成</h3><p>当前菜单已成为“校区管理”一级目录下的独立子页面。</p></article>
      <article><span>02</span><Braces :size="22" /><h3>权限编码已对齐</h3><p>页面预留权限编码 <code>{{ permissionCode }}</code>，与数据库权限树保持一致。</p></article>
      <article><span>03</span><Cable :size="22" /><h3>等待业务接口接入</h3><p>后端 Controller 与 DTO 完成后，可直接在当前路由替换为完整 CRUD 页面。</p></article>
    </section>
    <div class="coming-note"><span>当前状态</span><p>{{ planned ? '作业管理涉及文件上传下载，将按计划在 Day4 实现。' : '菜单入口、权限编码和页面骨架已经准备完成。' }}</p><ArrowRight :size="20" /></div>
  </div>
</template>