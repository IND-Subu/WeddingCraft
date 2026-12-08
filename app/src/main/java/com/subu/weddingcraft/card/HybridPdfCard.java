package com.subu.weddingcraft.card;

import android.content.Context;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDDocumentCatalog;
import com.tom_roush.pdfbox.pdmodel.PDDocumentNameDictionary;
import com.tom_roush.pdfbox.pdmodel.PDEmbeddedFilesNameTreeNode;
import com.tom_roush.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import com.tom_roush.pdfbox.pdmodel.common.filespecification.PDEmbeddedFile;


import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/** PDF attachment helpers for WeddingCraft hybrid invitation PDFs. */
public final class HybridPdfCard {
    public static final String ATTACHMENT_NAME = "WeddingCraft.wedcard";
    public static final String ATTACHMENT_MIME = WedCardFormat.MIME_TYPE;

    private HybridPdfCard() { }

    public static void initialize(Context context) {
        PDFBoxResourceLoader.init(context.getApplicationContext());
    }

    /** Adds the validated WCD1 file as an embedded PDF attachment. */
    public static void attachWcd1(Context context, File pdfFile, File wcd1File) throws Exception {
        initialize(context);
        try (PDDocument document = PDDocument.load(pdfFile);
             InputStream input = new FileInputStream(wcd1File)) {

            PDEmbeddedFile embedded = new PDEmbeddedFile(document, input);
            embedded.setSubtype(ATTACHMENT_MIME);
            embedded.setSize((int) wcd1File.length());
            Calendar now = Calendar.getInstance();
            embedded.setCreationDate(now);
            embedded.setModDate(now);

            PDComplexFileSpecification specification = new PDComplexFileSpecification();
            specification.setFile(ATTACHMENT_NAME);
            specification.setFileUnicode(ATTACHMENT_NAME);
            specification.setEmbeddedFile(embedded);
            specification.setEmbeddedFileUnicode(embedded);

            Map<String, PDComplexFileSpecification> names = new HashMap<>();
            names.put(ATTACHMENT_NAME, specification);

            PDEmbeddedFilesNameTreeNode embeddedFiles = new PDEmbeddedFilesNameTreeNode();
            embeddedFiles.setNames(names);

            PDDocumentCatalog catalog = document.getDocumentCatalog();
            PDDocumentNameDictionary nameDictionary = catalog.getNames();
            if (nameDictionary == null) {
                nameDictionary = new PDDocumentNameDictionary(catalog);
            }
            nameDictionary.setEmbeddedFiles(embeddedFiles);
            catalog.setNames(nameDictionary);

            File attached = new File(pdfFile.getParentFile(), pdfFile.getName() + ".attached");
            document.save(attached);
            if (!pdfFile.delete() || !attached.renameTo(pdfFile)) {
                // Keep the completed file available for recovery if replacement fails.
                throw new java.io.IOException("Unable to finalize hybrid PDF");
            }
        }
    }

    /** Extracts WeddingCraft's attachment to destination. Returns false if absent. */
    public static boolean extractWcd1(Context context, File pdfFile, File destination) throws Exception {
        initialize(context);
        try (PDDocument document = PDDocument.load(pdfFile)) {
            PDDocumentNameDictionary names = document.getDocumentCatalog().getNames();
            if (names == null || names.getEmbeddedFiles() == null
                    || names.getEmbeddedFiles().getNames() == null) {
                return false;
            }
            Map<String, PDComplexFileSpecification> files = names.getEmbeddedFiles().getNames();
            PDComplexFileSpecification specification = files.get(ATTACHMENT_NAME);
            if (specification == null) {
                // Accept the expected WeddingCraft MIME type even if another producer changes the name.
                for (PDComplexFileSpecification candidate : files.values()) {
                    if (candidate != null && candidate.getEmbeddedFile() != null
                            && ATTACHMENT_MIME.equalsIgnoreCase(candidate.getEmbeddedFile().getSubtype())) {
                        specification = candidate;
                        break;
                    }
                }
            }
            if (specification == null || specification.getEmbeddedFile() == null) return false;

            File parent = destination.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new java.io.IOException("Cannot create extraction directory");
            }
            File temp = new File(parent, destination.getName() + ".part");
            try (InputStream input = specification.getEmbeddedFile().createInputStream();
                 FileOutputStream output = new FileOutputStream(temp)) {
                byte[] buffer = new byte[8192];
                int count;
                long total = 0;
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > 50L * 1024L * 1024L) {
                        throw new java.io.IOException("Embedded WedCard exceeds size limit");
                    }
                    output.write(buffer, 0, count);
                }
                output.getFD().sync();
            } catch (Exception e) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
                throw e;
            }
            if (destination.exists() && !destination.delete()) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
                throw new java.io.IOException("Cannot replace extracted card");
            }
            if (!temp.renameTo(destination)) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
                throw new java.io.IOException("Cannot finalize extracted card");
            }
            return true;
        }
    }
}
