package com.lzh.models.student;

/** 保存当前请求对应的学生 ID，并在请求完成后由拦截器清理。 */
public final class StudentContext {

    private static final ThreadLocal<Long> STUDENT_ID = new ThreadLocal<>();

    private StudentContext() {
    }

    public static void setStudentId(Long studentId) {
        STUDENT_ID.set(studentId);
    }

    public static Long getStudentId() {
        return STUDENT_ID.get();
    }

    public static Long requireStudentId() {
        Long studentId = STUDENT_ID.get();
        if (studentId == null) {
            throw new IllegalStateException("当前请求没有学生身份");
        }
        return studentId;
    }

    public static void clear() {
        STUDENT_ID.remove();
    }
}
