package TP6;

import org.junit.jupiter.api.*;
import org.tribuo.*;
import org.tribuo.classification.Label;
import org.tribuo.classification.LabelFactory;
import org.tribuo.classification.evaluation.LabelEvaluation;
import org.tribuo.classification.evaluation.LabelEvaluator;
import org.tribuo.classification.sgd.linear.LogisticRegressionTrainer;
import org.tribuo.data.columnar.FieldProcessor;
import org.tribuo.data.columnar.RowProcessor;
import org.tribuo.data.columnar.processors.field.DoubleFieldProcessor;
import org.tribuo.data.columnar.processors.field.IdentityProcessor;
import org.tribuo.data.columnar.processors.response.FieldResponseProcessor;
import org.tribuo.data.csv.CSVDataSource;
import org.tribuo.evaluation.TrainTestSplitter;
import org.tribuo.impl.ArrayExample;

import java.io.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class LogistiqueLMIATests {

    private static final String fileName = "livraison_retards_dataset.csv";
    private static final String newFileName = "livraison_retards_dataset_converted.csv";
    private static final String modelFile = "livraison_regressor.ser";

    private static final Path input = Paths.get("src", "main", "resources", fileName);
    private static final Path output = Paths.get("src", "main", "resources", newFileName);
    private static final Path MODEL_PATH = Paths.get("src", "main", "resources", modelFile);

    private static LabelFactory labelFactory;
    private static LinkedHashMap<String, FieldProcessor> fieldProcessors;
    private static RowProcessor<Label> rowProcessor;
    private static CSVDataSource<Label> dataSource;

    private static MutableDataset<Label> train;
    private static MutableDataset<Label> test;
    private static Model<Label> model;

    @BeforeAll
    public static void setup() {
        labelFactory = new LabelFactory();
        fieldProcessors = new LinkedHashMap<>();
        configFile();
    }

    private static void configFile() {
        fieldProcessors.put("heure_decimal", new DoubleFieldProcessor("heure_decimal"));
        fieldProcessors.put("distance_km", new DoubleFieldProcessor("distance_km"));
        fieldProcessors.put("pluie", new IdentityProcessor("pluie"));
        fieldProcessors.put("jour_semaine", new IdentityProcessor("jour_semaine"));
        fieldProcessors.put("vehicule_type", new IdentityProcessor("vehicule_type"));

        FieldResponseProcessor<Label> responseProcessor = new FieldResponseProcessor<>("retard", "non", labelFactory);
        rowProcessor = new RowProcessor<>(responseProcessor, fieldProcessors);
    }

    @Test
    @Order(1)
    void prepareDatasets() {
        HeureDepartPreprocessor.convertPreprocessor(input, output);

        assertTrue(output.toFile().exists(), "Le fichier converti doit exister");
        assertTrue(output.toFile().length() > 0, "Le fichier converti ne doit pas être vide");
    }

    @Test
    @Order(2)
    void loadDatasets() throws IOException {
        dataSource = new CSVDataSource<>(output, rowProcessor, true);
        assertNotNull(dataSource, "La source de données ne doit pas être null");
    }

    @Test
    @Order(3)
    void splitTrainTest() {
        var splitter = new TrainTestSplitter<>(dataSource, 0.8, 42L);
        train = new MutableDataset<>(splitter.getTrain());
        test = new MutableDataset<>(splitter.getTest());
    }

    @Test
    @Order(4)
    void training() {
        var trainer = new LogisticRegressionTrainer();
        model = trainer.train(train);
    }

    @Test
    @Order(5)
    void evaluator() {
        var evaluator = new LabelEvaluator();
        LabelEvaluation evaluation = evaluator.evaluate(model, test);
        System.out.println("=== Résultats de l'évaluation ===");
        System.out.println(evaluation.toString());
    }

    @Test
    @Order(6)
    void saveModel() throws Exception {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(MODEL_PATH.toFile()))) {
            oos.writeObject(model);
        }
    }

    @Test
    @Order(7)
    @SuppressWarnings("unchecked")
    void predictor() throws Exception {
        Model<Label> loadedModel;
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(MODEL_PATH.toFile()))) {
            loadedModel = (Model<Label>) ois.readObject();
        }

        Example<Label> example = new ArrayExample<>(new Label("non"));
        example.add(new Feature("distance_km@value", 120.0));
        example.add(new Feature("heure_decimal@value", 8.0));
        example.add(new Feature("pluie@non", 0.0));
        example.add(new Feature("jour_semaine@mercredi", 2.0));
        example.add(new Feature("vehicule_type@camionnette", 1.0));

        Prediction<Label> prediction = loadedModel.predict(example);
        System.out.println("\n=== Prédiction ===");
        System.out.println("Résultat attendu pour l'exemple : " + prediction.getOutput().getLabel());
    }

    @AfterAll
    public static void tearDown() {
        if (output.toFile().exists()) {
            boolean deleted = output.toFile().delete();
            assertTrue(deleted, "Le fichier converti doit être supprimé après les tests");
        }
        if (MODEL_PATH.toFile().exists()) {
            boolean deleted = MODEL_PATH.toFile().delete();
            assertTrue(deleted, "Le fichier du modèle doit être supprimé après les tests");
        }
    }
}