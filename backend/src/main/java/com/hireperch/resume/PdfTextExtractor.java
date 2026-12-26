package com.hireperch.resume;

import com.hireperch.common.BadRequestException;
import java.io.IOException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

@Component
public class PdfTextExtractor {

  static final int MAX_PAGES = 20;
  static final int MAX_CHARS = 100_000;

  public static boolean looksLikePdf(byte[] bytes) {
    return bytes.length >= 5
        && bytes[0] == '%'
        && bytes[1] == 'P'
        && bytes[2] == 'D'
        && bytes[3] == 'F'
        && bytes[4] == '-';
  }

  /** Returns the text layer, or an empty string for scanned (image-only) PDFs. */
  public String extract(byte[] pdf) {
    try (PDDocument doc = Loader.loadPDF(pdf)) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      stripper.setEndPage(Math.min(doc.getNumberOfPages(), MAX_PAGES));
      String text =
          stripper.getText(doc).replaceAll("[ \\t]+", " ").replaceAll("\\n{3,}", "\n\n").strip();
      return text.length() > MAX_CHARS ? text.substring(0, MAX_CHARS) : text;
    } catch (InvalidPasswordException e) {
      throw new BadRequestException("Password-protected PDFs are not supported");
    } catch (IOException e) {
      throw new BadRequestException("The file could not be read as a PDF");
    }
  }
}
