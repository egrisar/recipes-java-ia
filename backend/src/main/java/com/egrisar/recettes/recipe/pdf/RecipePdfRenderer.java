package com.egrisar.recettes.recipe.pdf;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.egrisar.recettes.recipe.api.RecipeDtos.IngredientLineResponse;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeResponse;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

/**
 * Mise en page A4 d'une recette. Les notes personnelles ne sont jamais incluses.
 * Les caractères hors WinAnsi (police standard PDF) sont translittérés ou remplacés par « ? ».
 */
@Component
public class RecipePdfRenderer {

    private static final float MARGIN = 56f;
    private static final float TITLE_SIZE = 22f;
    private static final float HEADING_SIZE = 13f;
    private static final float BODY_SIZE = 11f;
    private static final float LEADING = 15f;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")
            .withZone(ZoneId.of("Europe/Paris"));
    private static final Map<Character, String> REPLACEMENTS = Map.of(
            '\u2019', "'", '\u2018', "'", '\u201C', "\"", '\u201D', "\"",
            '\u2013', "-", '\u2014', "-", '\u2026', "...", '\u0153', "oe", '\u0152', "OE",
            '\u00A0', " ");

    public byte[] render(RecipeResponse recipe) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(document);
            writer.title(clean(recipe.name()));
            writer.body(meta(recipe));
            if (recipe.description() != null && !recipe.description().isBlank()) {
                writer.paragraph(clean(recipe.description()));
            }
            writer.heading("Ingrédients");
            for (IngredientLineResponse line : recipe.ingredients()) {
                writer.bullet(ingredientText(line));
            }
            writer.heading("Étapes");
            int index = 1;
            for (String step : recipe.steps()) {
                writer.paragraph(index++ + ". " + clean(step));
            }
            writer.footer("Exporté le " + DATE.format(recipe.updatedAt()) + " depuis le carnet de recettes");
            writer.close();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Génération du PDF impossible", e);
        }
    }

    private static String meta(RecipeResponse recipe) {
        List<String> parts = new ArrayList<>();
        parts.add(difficulty(recipe.difficulty()));
        parts.add(recipe.servings() + " pers.");
        if (recipe.preparationMinutes() != null) parts.add("préparation " + recipe.preparationMinutes() + " min");
        if (recipe.cookingMinutes() != null) parts.add("cuisson " + recipe.cookingMinutes() + " min");
        if (recipe.restingMinutes() != null && recipe.restingMinutes() > 0) parts.add("repos " + recipe.restingMinutes() + " min");
        return String.join(" · ", parts);
    }

    private static String difficulty(String code) {
        return switch (code) {
            case "EASY" -> "Facile";
            case "MEDIUM" -> "Moyenne";
            case "HARD" -> "Difficile";
            default -> code;
        };
    }

    private static String ingredientText(IngredientLineResponse line) {
        StringBuilder text = new StringBuilder("• ");
        if (line.quantity() != null) {
            text.append(format(line.quantity())).append(' ');
        }
        if (line.unitName() != null) {
            text.append(line.unitName()).append(' ');
        }
        text.append(line.ingredientName());
        if (line.note() != null && !line.note().isBlank()) {
            text.append(" (").append(line.note()).append(')');
        }
        return clean(text.toString());
    }

    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    static String clean(String value) {
        StringBuilder out = new StringBuilder();
        for (char c : value.toCharArray()) {
            String replacement = REPLACEMENTS.get(c);
            if (replacement != null) {
                out.append(replacement);
            } else if (c < 256) {
                out.append(c);
            } else {
                out.append('?');
            }
        }
        return out.toString();
    }

    /** Écriture séquentielle avec retour à la ligne et saut de page automatique. */
    private static final class PdfWriter {

        private final PDDocument document;
        private final float width = PDRectangle.A4.getWidth() - 2 * MARGIN;
        private PDPageContentStream stream;
        private float y;

        PdfWriter(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        private void newPage() throws IOException {
            if (stream != null) {
                stream.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            stream = new PDPageContentStream(document, page);
            y = PDRectangle.A4.getHeight() - MARGIN;
        }

        private void ensure(float needed) throws IOException {
            if (y - needed < MARGIN) {
                newPage();
            }
        }

        void title(String text) throws IOException {
            write(text, Standard14Fonts.FontName.HELVETICA_BOLD, TITLE_SIZE, 28f);
        }

        void body(String text) throws IOException {
            write(text, Standard14Fonts.FontName.HELVETICA, BODY_SIZE, LEADING + 4);
        }

        void paragraph(String text) throws IOException {
            write(text, Standard14Fonts.FontName.HELVETICA, BODY_SIZE, LEADING);
            y -= 6;
        }

        void heading(String text) throws IOException {
            ensure(LEADING * 3);
            y -= 10;
            write(text, Standard14Fonts.FontName.HELVETICA_BOLD, HEADING_SIZE, LEADING + 4);
        }

        void bullet(String text) throws IOException {
            write(text, Standard14Fonts.FontName.HELVETICA, BODY_SIZE, LEADING);
        }

        void footer(String text) throws IOException {
            y -= 20;
            write(text, Standard14Fonts.FontName.HELVETICA_OBLIQUE, 9f, 12f);
        }

        void close() throws IOException {
            if (stream != null) {
                stream.close();
                stream = null;
            }
        }

        private void write(String text, Standard14Fonts.FontName name, float size, float leading) throws IOException {
            PDType1Font font = new PDType1Font(name);
            for (String line : wrap(text, font, size)) {
                ensure(leading);
                stream.beginText();
                stream.setFont(font, size);
                stream.newLineAtOffset(MARGIN, y);
                stream.showText(line);
                stream.endText();
                y -= leading;
            }
        }

        private List<String> wrap(String text, PDType1Font font, float size) throws IOException {
            List<String> lines = new ArrayList<>();
            StringBuilder current = new StringBuilder();
            for (String word : text.split(" ")) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (textWidth(candidate, font, size) <= width) {
                    current.setLength(0);
                    current.append(candidate);
                } else {
                    if (!current.isEmpty()) {
                        lines.add(current.toString());
                    }
                    current.setLength(0);
                    current.append(word);
                }
            }
            if (!current.isEmpty() || lines.isEmpty()) {
                lines.add(current.toString());
            }
            return lines;
        }

        private static float textWidth(String text, PDType1Font font, float size) throws IOException {
            return font.getStringWidth(text) / 1000f * size;
        }
    }
}
