export interface AdminStudent {
  id: number; studentNo: string; studentName: string; studentPhone: string; gender?: string;
  education: string; gradeYear: number; school: string; major?: string; teachingMode: string;
  classId?: number; classPeriod?: string; courseName?: string; campusLocation?: string;
  studentTag?: string; status: 'ACTIVE' | 'INACTIVE'; assignmentStatus: 'UNASSIGNED' | 'ASSIGNED'; createdAt?: string;
}
export interface StudentClassOption {
  classId: number; classPeriod: string; courseId: number; courseName: string; campusId: number;
  campusLocation: string; teachingMode: string; currentStudentCount: number; firstScheduleDate?: string;
}
export interface StudentPage { pageNum: number; pageSize: number; total: number; list: AdminStudent[] }
