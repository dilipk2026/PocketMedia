package com.pocketmedia.app.server;

import java.io.IOException;
import java.util.logging.Filter;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import fi.iki.elonen.NanoHTTPD;

public class NanoHttpdLoggerFilter implements Filter {

    public static synchronized void applyFilter() {
        try {
            Filter filter = new NanoHttpdLoggerFilter();

            String[] loggerNames = new String[]{
                    NanoHTTPD.class.getName(),
                    "fi.iki.elonen.NanoHTTPD",
                    "fi.iki.elonen",
                    "NanoHTTPD",
                    "" // Root logger
            };

            for (String name : loggerNames) {
                Logger logger = Logger.getLogger(name);
                logger.setFilter(filter);
                Handler[] handlers = logger.getHandlers();
                for (Handler handler : handlers) {
                    if (handler != null) {
                        handler.setFilter(filter);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean isLoggable(LogRecord record) {
        if (record == null) return true;

        Throwable thrown = record.getThrown();
        String logMsg = record.getMessage();

        return !isBrokenPipeException(thrown) && !isBrokenPipeMessage(logMsg);
    }

    public static boolean isBrokenPipeException(Throwable thrown) {
        for (Throwable current = thrown; current != null; current = (current.getCause() != current) ? current.getCause() : null) {
            if (current instanceof IOException) {
                String message = current.getMessage();
                if (message != null) {
                    String lower = message.toLowerCase();
                    if (lower.contains("broken pipe") ||
                            lower.contains("connection reset") ||
                            lower.contains("socket closed") ||
                            lower.contains("epipe") ||
                            lower.contains("connection abort") ||
                            lower.contains("stream closed") ||
                            lower.contains("software caused connection abort")) {
                        return true;
                    }
                }
            }
            String className = current.getClass().getName();
            if (className.contains("SocketException") || className.contains("EPIPE")) {
                String message = current.getMessage();
                if (message == null || message.toLowerCase().contains("broken pipe") || message.toLowerCase().contains("epipe")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isBrokenPipeMessage(String logMsg) {
        if (logMsg == null) return false;
        String lower = logMsg.toLowerCase();
        return lower.contains("could not send response to the client") ||
                lower.contains("broken pipe") ||
                lower.contains("connection reset");
    }
}
