package hu.bme.mit.smartmobility.lockfocusbot.Service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class HostService {

    private static final String START_TAG = "# FOCUS_BOT_START";
    private static final String END_TAG = "# FOCUS_BOT_END";

    @Value("${focus.blocked-domains}")
    private List<String> blockedDomains;

    private final Path hostsPath;

    public HostService() {
        this.hostsPath = resolveHostsPath();
    }

    private Path resolveHostsPath() {
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) {
            // Windows environment
            return Paths.get(System.getenv("SystemRoot") + "\\System32\\drivers\\etc\\hosts");
        } else {
            // Linux/Mac environment
            return Paths.get("/etc/hosts");
        }
    }

    public synchronized void blockDomains() {
        try {
            File hostsFile = hostsPath.toFile();

            // 1. Force Java to make the file writable
            if (hostsFile.exists()) {
                hostsFile.setWritable(true);
            }

            // Warn if it still seems read-only, but DO NOT RETURN, proceed with attempt
            if (!Files.isWritable(hostsPath)) {
                log.warn("⚠️ The hosts file still appears to be Read-Only. Make sure you opened the IDE as an Administrator!");
            }

            List<String> lines = Files.readAllLines(hostsPath, StandardCharsets.UTF_8);

            // Check if domains are already blocked to prevent duplicates
            if (lines.stream().anyMatch(line -> line.contains(START_TAG))) {
                log.info("ℹ️ Domains are already blocked.");
                return;
            }

            // Add new lines
            List<String> newLines = new ArrayList<>(lines);
            newLines.add(START_TAG);
            for (String domain : blockedDomains) {
                newLines.add("127.0.0.1 " + domain.trim());
                newLines.add("::1 " + domain.trim()); // IPv6 support
            }
            newLines.add(END_TAG);

            // Write to the file
            Files.write(hostsPath, newLines, StandardCharsets.UTF_8);
            log.info("✅ Domains successfully blocked.");

        } catch (IOException e) {
            log.error("❌ Error occurred while blocking domains: ", e);
        }
    }

    public synchronized void unblockDomains() {
        try {
            File hostsFile = hostsPath.toFile();

            // Force Java to make the file writable
            if (hostsFile.exists()) {
                hostsFile.setWritable(true);
            }

            if (!Files.isWritable(hostsPath)) {
                log.warn("⚠️ The hosts file still appears to be Read-Only. Make sure you opened the IDE as an Administrator!");
            }

            List<String> lines = Files.readAllLines(hostsPath, StandardCharsets.UTF_8);
            List<String> cleanedLines = new ArrayList<>();
            boolean insideBlock = false;
            boolean changed = false;

            for (String line : lines) {
                // Enter the block when START_TAG is found
                if (line.contains(START_TAG)) {
                    insideBlock = true;
                    changed = true; // Indicates we found a block to remove
                    continue;
                }
                // Exit the block when END_TAG is found
                if (line.contains(END_TAG)) {
                    insideBlock = false;
                    continue;
                }

                // Add regular lines (outside our block) to the clean list
                if (!insideBlock) {
                    cleanedLines.add(line);
                }
            }

            // Write back to the file only if a change was made
            if (changed) {
                Files.write(hostsPath, cleanedLines, StandardCharsets.UTF_8);
                log.info("✅ Domains successfully unblocked (hosts file cleaned).");
            } else {
                log.info("ℹ️ No blocks found to clean.");
            }

        } catch (IOException e) {
            log.error("❌ Error occurred while unblocking domains: ", e);
        }
    }
}