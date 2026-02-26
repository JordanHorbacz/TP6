package TP6;

import java.io.*;
import java.nio.file.Path;

public class HeureDepartPreprocessor {

    public static void convertPreprocessor(Path inputPath, Path outputPath) {
        try (BufferedReader br = new BufferedReader(new FileReader(inputPath.toFile()));
             BufferedWriter bw = new BufferedWriter(new FileWriter(outputPath.toFile()))) {

            String line = br.readLine();
            if (line == null) return;

            // 1. Gérer l'en-tête (remplacer heure_depart par heure_decimal)
            String[] headers = line.split(",");
            int heureIndex = -1;
            for (int i = 0; i < headers.length; i++) {
                if (headers[i].trim().equals("heure_depart")) {
                    headers[i] = "heure_decimal";
                    heureIndex = i;
                    break;
                }
            }
            bw.write(String.join(",", headers));
            bw.newLine();

            // 2. Traiter chaque ligne de données
            while ((line = br.readLine()) != null) {
                String[] columns = line.split(",");
                if (heureIndex != -1 && columns.length > heureIndex) {
                    String timeStr = columns[heureIndex].trim();
                    if (timeStr.contains(":")) {
                        String[] timeParts = timeStr.split(":");
                        // Conversion : Heures + (Minutes / 60)
                        double decimalTime = Integer.parseInt(timeParts[0]) + (Integer.parseInt(timeParts[1]) / 60.0);
                        columns[heureIndex] = String.valueOf(decimalTime);
                    }
                }
                bw.write(String.join(",", columns));
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Erreur lors du prétraitement du fichier CSV : " + e.getMessage());
        }
    }
}