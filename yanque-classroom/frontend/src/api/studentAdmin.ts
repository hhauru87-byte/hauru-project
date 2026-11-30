import http, { request } from './http'
import type { StudentClassOption, StudentPage } from '@/types/studentAdmin'

/** 正式学生档案与 student.class_id 分班接口。 */
export const getAdminStudents = (params: Record<string, unknown>) => request<StudentPage>(http.get('/api/students', { params }))
export const getStudentClassOptions = (studentId: number) => request<StudentClassOption[]>(http.get(`/api/students/${studentId}/class-options`))
export const assignStudentClass = (studentId: number, classId: number | null) => request<void>(http.put(`/api/students/${studentId}/class`, { classId }))
export const setStudentStatus = (studentId: number, status: 'ACTIVE' | 'INACTIVE') => request<void>(http.put(`/api/students/${studentId}/status`, { status }))
