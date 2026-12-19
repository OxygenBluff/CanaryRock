package com.example.canaryrock.utils;

import android.content.Context;
import android.net.Uri;

import androidx.documentfile.provider.DocumentFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import lombok.NoArgsConstructor;

@NoArgsConstructor
public final class FileInjector {
    public static Uri inject(Context context,Uri treeUri, String name, String extension, String content)
        throws IOException{

        if (context == null || treeUri == null) {
            throw new IllegalArgumentException("Context and folder URI are required");
        }

        if (name == null || extension == null || content == null) {
            throw new IllegalArgumentException("File name, extension, and content are required");
        }

        //DocumentFile.fromTreeUri -> wraps the Uri
        DocumentFile rootDir = DocumentFile.fromTreeUri(context, treeUri);

        //rootDir == null -> Uri isn't valid
        // + need write permissions on it
        if (rootDir == null || !rootDir.canWrite()) {
            throw new IOException("Selected folder is not writable");
        }


        String baseName = name.trim().replaceAll("(?i)\\.(env|json|conf|csv)$", "");
        //(?i) = CASE INSENSITIVE !

        if(baseName.isEmpty()){
            throw new IllegalArgumentException("select a file name to create the rock");
        }

        String fullName = baseName + extension;


        DocumentFile targetFile = rootDir.createFile("application/octet-stream", fullName);
        //returns a DocumentFile or null on failure
        if (targetFile == null) {
            throw new IOException("Failed to create file in selected folder");
        }

        try (OutputStream out = context.getContentResolver().openOutputStream(targetFile.getUri(), "wt")) {
            if (out == null) {
                throw new IOException("Unable to open output stream for file");
            }
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }

        return targetFile.getUri();
        //= Uri pointing to the doc inside STORAGE PROVIDER not a raw file path !!
        // content://








    }
}
