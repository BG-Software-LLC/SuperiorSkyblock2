package com.bgsoftware.superiorskyblock.core.remote;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.net.ssl.HttpsURLConnection;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class RemoteHubDownloader {

    private static final Gson GSON = new Gson();
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 10000;

    private final String jenkinsUrl;

    public RemoteHubDownloader(String jenkinsUrl) {
        this.jenkinsUrl = jenkinsUrl;
    }

    /**
     * Download the latest artifact into the given directory.
     *
     * @param outputDir    The directory to download the file to.
     * @param onDownloaded Called once the file was fully downloaded, before it is moved into its final location.
     *                     Old versions of the file should be removed here, so they are kept if the download fails.
     */
    public File download(File outputDir, Runnable onDownloaded) throws IOException {
        JsonObject apiResponse = readJenkinsJsonAPI();
        JsonObject artifact = apiResponse.getAsJsonArray("artifacts").get(0).getAsJsonObject();
        String fileName = artifact.get("fileName").getAsString();
        return downloadFileInternal(fileName, outputDir, onDownloaded);
    }

    private JsonObject readJenkinsJsonAPI() throws IOException {
        HttpsURLConnection conn = (HttpsURLConnection) new URL(this.jenkinsUrl + "api/json").openConnection();
        conn.setRequestMethod("GET");
        setTimeouts(conn);

        StringBuilder jsonContents = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null)
                jsonContents.append(line);
        }

        return GSON.fromJson(jsonContents.toString(), JsonObject.class);
    }

    private File downloadFileInternal(String fileName, File outputDir, Runnable onDownloaded) throws IOException {
        String downloadURL = this.jenkinsUrl + "artifact/target/" + fileName;

        if (!outputDir.exists())
            outputDir.mkdirs();

        File outputFile = new File(outputDir, fileName);
        // The file must not end with .jar, otherwise a partial download may be loaded as a module.
        Path tempFile = new File(outputDir, fileName + ".tmp").toPath();

        try {
            URLConnection conn = new URL(downloadURL).openConnection();
            setTimeouts(conn);

            try (InputStream inputStream = conn.getInputStream()) {
                long downloadedBytes = Files.copy(inputStream, tempFile, StandardCopyOption.REPLACE_EXISTING);
                long expectedBytes = conn.getContentLengthLong();
                if (expectedBytes >= 0 && downloadedBytes != expectedBytes)
                    throw new IOException("Downloaded only " + downloadedBytes + "/" + expectedBytes + " bytes of " + fileName);
            }

            onDownloaded.run();

            Files.move(tempFile, outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tempFile);
        }

        return outputFile;
    }

    private static void setTimeouts(URLConnection conn) {
        conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(READ_TIMEOUT_MS);
    }

}
