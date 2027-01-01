package com.rxconflict.rxconflict.helpers;

public class SessionManager {

    private static ScanSession scanSession = new ScanSession();

    public static ScanSession getSession() {
        return scanSession;
    }
}
