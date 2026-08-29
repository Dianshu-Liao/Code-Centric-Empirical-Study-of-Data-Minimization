package com.example.apilogger.util;

import android.content.Context;
import android.os.Environment;

import com.example.apilogger.model.ApiLogEntry;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LogFileExporter {

    private final LogRepository logRepository;

    public LogFileExporter(LogRepository logRepository) {
        this.logRepository = logRepository;
    }

    public File exportToFile(Context context) throws IOException {
        List<ApiLogEntry> logs = logRepository.getAllLogs();

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "api_logs_" + timestamp + ".txt";

        File exportDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (exportDir == null) {
            exportDir = context.getFilesDir();
        }
        if (!exportDir.exists()) {
            exportDir.mkdirs();
        }

        File file = new File(exportDir, fileName);

        try (FileWriter writer = new FileWriter(file)) {
            writer.write("══════════════════════════════════════════════\n");
            writer.write("  API LOG EXPORT\n");
            writer.write("  Exported: " + new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()) + "\n");
            writer.write("  Total entries: " + logs.size() + "\n");
            writer.write("══════════════════════════════════════════════\n\n");

            for (int i = 0; i < logs.size(); i++) {
                ApiLogEntry log = logs.get(i);
                writer.write("── Entry #" + (i + 1) + " ");
                writer.write("[" + log.getLogType() + "] ");
                writer.write(log.getFormattedTimestamp() + " ──\n");
                writer.write("Method:   " + log.getMethod() + "\n");
                writer.write("URL:      " + log.getUrl() + "\n");

                if (log.getLogType() == ApiLogEntry.LogType.ERROR) {
                    writer.write("ERROR:    " + log.getErrorMessage() + "\n");
                }

                if (!log.getRequestHeaders().isEmpty()) {
                    writer.write("── Request Headers ──\n");
                    writer.write(log.getRequestHeaders() + "\n");
                }

                if (!log.getRequestBody().isEmpty()) {
                    writer.write("── Request Body ──\n");
                    writer.write(log.getRequestBody() + "\n");
                }

                if (log.getLogType() == ApiLogEntry.LogType.RESPONSE) {
                    writer.write("Response: " + log.getResponseCode() + "\n");
                    writer.write("Duration: " + log.getDurationMs() + "ms\n");
                    if (!log.getResponseHeaders().isEmpty()) {
                        writer.write("── Response Headers ──\n");
                        writer.write(log.getResponseHeaders() + "\n");
                    }
                    if (!log.getResponseBody().isEmpty()) {
                        writer.write("── Response Body ──\n");
                        writer.write(log.getResponseBody() + "\n");
                    }
                }
                writer.write("\n");
            }

            writer.write("══════════════════════════════════════════════\n");
            writer.write("  END OF LOG\n");
            writer.write("══════════════════════════════════════════════\n");
            writer.flush();
        }

        return file;
    }
}
