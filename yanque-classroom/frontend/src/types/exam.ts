export type QuestionType = 'SINGLE' | 'MULTIPLE' | 'JUDGE' | 'FILL' | 'SHORT' | 'PROGRAMMING'
export type Difficulty = 'VERY_EASY' | 'EASY' | 'NORMAL' | 'HARD' | 'VERY_HARD'

export interface ExamCourse { id: number; courseName: string }
export interface ExamClass { id: number; classPeriod: string; courseId: number; courseName: string; campusLocation: string }
export interface Invigilator { id: number; userName: string; phone?: string }
export interface ExamOptions { courses: ExamCourse[]; classes: ExamClass[]; invigilators: Invigilator[]; stages: string[] }

export interface QuestionOption { id?: number; optionKey: string; optionContent: string; sortOrder?: number }
export interface QuestionCourse { courseId: number; courseName?: string; stageName: string }
export interface ExamQuestion {
  id: number; questionType: QuestionType; questionContent: string; answerContent: string
  analysisContent?: string; difficulty: Difficulty; status: 'ENABLED' | 'DISABLED'
  courseNames?: string; stageNames?: string; paperUseCount?: number
  options?: QuestionOption[]; courseStages?: QuestionCourse[]
}
export interface QuestionSaveRequest extends Omit<ExamQuestion, 'id' | 'courseNames' | 'stageNames' | 'paperUseCount'> {}

export interface PaperQuestion { questionId: number; questionScore: number; questionType?: QuestionType; questionContent?: string; difficulty?: Difficulty }
export interface ExamPaper {
  id: number; paperName: string; courseId: number; courseName: string; stageName?: string
  totalScore: number; questionCount?: number; examUseCount?: number; questions?: PaperQuestion[]
}
export interface PaperSaveRequest { paperName: string; courseId: number; stageName?: string; totalScore: number; questions: PaperQuestion[] }

export interface ExamSchedule {
  id: number; paperId: number; paperName: string; totalScore?: number; courseId?: number; courseName?: string
  classId: number; classPeriod: string; campusLocation?: string; startTime: string; endTime: string
  durationMinutes: number; invigilatorUserId: number; invigilatorName?: string; answerVisible: boolean
  submissionCount?: number; gradedCount?: number
}
export interface ExamSaveRequest { paperId: number; classId: number; startTime: string; endTime: string; durationMinutes: number; invigilatorUserId: number }
export interface Submission { recordId: number; studentId: number; studentNo: string; studentName: string; status: string; gradingStatus: string; score?: number; submitTime?: string }
export interface SubmissionAnswer { answerId: number; questionId: number; questionContent: string; questionType: QuestionType; questionScore: number; answerContent?: string; correctAnswer: string; analysisContent?: string; score?: number }
export interface SubmissionDetail extends Submission { examId: number; paperName: string; answers: SubmissionAnswer[] }
