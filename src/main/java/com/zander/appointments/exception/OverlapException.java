package com.zander.appointments.exception;

public class OverlapException extends Throwable {
    private final int tutorID;
    public OverlapException(String timeSlotConflicts, int tutorID) {
        super(timeSlotConflicts);
        this.tutorID=tutorID;
    }
    public int getTutorID(){return tutorID;}
}
