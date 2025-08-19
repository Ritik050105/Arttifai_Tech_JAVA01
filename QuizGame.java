import javafx.animation.*;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.*;

public class QuizGame extends Application {
    // UI Components
    private Stage primaryStage;
    private Scene welcomeScene, quizScene, resultsScene;
    private VBox quizLayout;
    private Label questionLabel, timerLabel, scoreLabel;
    private ProgressBar timerProgress;
    private Button[] optionButtons;
    private Text resultsText;
    
    // Game state
    private List<Question> questions;
    private int currentQuestionIndex = 0;
    private int score = 0;
    private Timeline timer;
    private int timePerQuestion = 15; // seconds
    
    // Categories and difficulties
    private ComboBox<String> categoryComboBox;
    private ComboBox<String> difficultyComboBox;
    
    // Media players for sound effects
    private MediaPlayer correctSound, wrongSound, timeoutSound;
    
    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.setTitle("Quiz Game with Timer");
        
        // Initialize sound effects
        initializeSounds();
        
        // Create the scenes
        createWelcomeScene();
        createQuizScene();
        createResultsScene();
        
        // Show the welcome scene first
        primaryStage.setScene(welcomeScene);
        primaryStage.setResizable(false);
        primaryStage.show();
    }
    
    private void initializeSounds() {
        try {
            // In a real implementation, you would load actual sound files
            // These are placeholder media objects
            Media correctMedia = new Media("https://example.com/correct.mp3");
            Media wrongMedia = new Media("https://example.com/wrong.mp3");
            Media timeoutMedia = new Media("https://example.com/timeout.mp3");
            
            correctSound = new MediaPlayer(correctMedia);
            wrongSound = new MediaPlayer(wrongMedia);
            timeoutSound = new MediaPlayer(timeoutMedia);
        } catch (Exception e) {
            System.out.println("Could not load sound files: " + e.getMessage());
        }
    }
    
    private void createWelcomeScene() {
        VBox layout = new VBox(20);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(40));
        layout.setStyle("-fx-background-color: linear-gradient(to bottom, #4e54c8, #8f94fb);");
        
        // Title
        Text title = new Text("Quiz Game with Timer");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 36));
        title.setFill(Color.WHITE);
        
        // Subtitle
        Text subtitle = new Text("Test your knowledge against the clock!");
        subtitle.setFont(Font.font("Arial", 18));
        subtitle.setFill(Color.WHITE);
        
        // Category selection
        HBox categoryBox = new HBox(10);
        categoryBox.setAlignment(Pos.CENTER);
        Label categoryLabel = new Label("Category:");
        categoryLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        categoryLabel.setTextFill(Color.WHITE);
        
        categoryComboBox = new ComboBox<>();
        categoryComboBox.getItems().addAll("General Knowledge", "Science", "History", "Geography", "Entertainment");
        categoryComboBox.setValue("General Knowledge");
        categoryComboBox.setStyle("-fx-font-size: 14px;");
        
        categoryBox.getChildren().addAll(categoryLabel, categoryComboBox);
        
        // Difficulty selection
        HBox difficultyBox = new HBox(10);
        difficultyBox.setAlignment(Pos.CENTER);
        Label difficultyLabel = new Label("Difficulty:");
        difficultyLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        difficultyLabel.setTextFill(Color.WHITE);
        
        difficultyComboBox = new ComboBox<>();
        difficultyComboBox.getItems().addAll("Easy", "Medium", "Hard");
        difficultyComboBox.setValue("Medium");
        difficultyComboBox.setStyle("-fx-font-size: 14px;");
        
        difficultyBox.getChildren().addAll(difficultyLabel, difficultyComboBox);
        
        // Start button
        Button startButton = new Button("Start Quiz");
        startButton.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-color: #2ecc71; -fx-text-fill: white;");
        startButton.setOnAction(e -> {
            initializeQuiz();
            primaryStage.setScene(quizScene);
            displayQuestion();
        });
        
        layout.getChildren().addAll(title, subtitle, categoryBox, difficultyBox, startButton);
        welcomeScene = new Scene(layout, 700, 500);
    }
    
    private void createQuizScene() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f5f5f5;");
        
        // Top section with score and timer
        HBox topBar = new HBox(20);
        topBar.setPadding(new Insets(15));
        topBar.setAlignment(Pos.CENTER);
        topBar.setStyle("-fx-background-color: #34495e;");
        
        scoreLabel = new Label("Score: 0");
        scoreLabel.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        scoreLabel.setTextFill(Color.WHITE);
        
        timerLabel = new Label("Time: " + timePerQuestion + "s");
        timerLabel.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        timerLabel.setTextFill(Color.WHITE);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        topBar.getChildren().addAll(scoreLabel, spacer, timerLabel);
        
        // Center area for questions and options
        quizLayout = new VBox(30);
        quizLayout.setAlignment(Pos.CENTER);
        quizLayout.setPadding(new Insets(40));
        
        questionLabel = new Label();
        questionLabel.setWrapText(true);
        questionLabel.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        questionLabel.setAlignment(Pos.CENTER);
        questionLabel.setMaxWidth(Double.MAX_VALUE);
        
        // Timer progress bar
        timerProgress = new ProgressBar(1.0);
        timerProgress.setPrefWidth(500);
        timerProgress.setPrefHeight(20);
        timerProgress.setStyle("-fx-accent: #3498db;");
        
        // Options grid
        GridPane optionsGrid = new GridPane();
        optionsGrid.setHgap(15);
        optionsGrid.setVgap(15);
        optionsGrid.setAlignment(Pos.CENTER);
        
        optionButtons = new Button[4];
        for (int i = 0; i < 4; i++) {
            optionButtons[i] = new Button();
            optionButtons[i].setPrefSize(250, 60);
            optionButtons[i].setFont(Font.font("Arial", 16));
            optionButtons[i].setStyle("-fx-background-color: #ecf0f1; -fx-border-color: #bdc3c7; -fx-border-width: 2px;");
            
            final int index = i;
            optionButtons[i].setOnAction(e -> checkAnswer(index));
            
            optionsGrid.add(optionButtons[i], i % 2, i / 2);
        }
        
        quizLayout.getChildren().addAll(questionLabel, timerProgress, optionsGrid);
        
        root.setTop(topBar);
        root.setCenter(quizLayout);
        
        quizScene = new Scene(root, 700, 500);
    }
    
    private void createResultsScene() {
        VBox layout = new VBox(30);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(40));
        layout.setStyle("-fx-background-color: linear-gradient(to bottom, #4e54c8, #8f94fb);");
        
        Text title = new Text("Quiz Results");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 36));
        title.setFill(Color.WHITE);
        
        resultsText = new Text();
        resultsText.setFont(Font.font("Arial", 20));
        resultsText.setFill(Color.WHITE);
        
        Button restartButton = new Button("Play Again");
        restartButton.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-color: #2ecc71; -fx-text-fill: white;");
        restartButton.setOnAction(e -> primaryStage.setScene(welcomeScene));
        
        Button exitButton = new Button("Exit");
        exitButton.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-color: #e74c3c; -fx-text-fill: white;");
        exitButton.setOnAction(e -> primaryStage.close());
        
        HBox buttonBox = new HBox(20);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.getChildren().addAll(restartButton, exitButton);
        
        layout.getChildren().addAll(title, resultsText, buttonBox);
        resultsScene = new Scene(layout, 700, 500);
    }
    
    private void initializeQuiz() {
        // Reset game state
        currentQuestionIndex = 0;
        score = 0;
        scoreLabel.setText("Score: 0");
        
        // Generate questions based on selected category and difficulty
        String category = categoryComboBox.getValue();
        String difficulty = difficultyComboBox.getValue();
        
        questions = generateQuestions(category, difficulty);
    }
    
    private List<Question> generateQuestions(String category, String difficulty) {
        // In a real implementation, this would fetch from a database or API
        // For this example, we'll use hardcoded questions
        
        List<Question> questionList = new ArrayList<>();
        
        // Sample questions
        questionList.add(new Question(
            "What is the capital of France?",
            new String[]{"London", "Paris", "Berlin", "Madrid"},
            1,
            "Geography"
        ));
        
        questionList.add(new Question(
            "Which planet is known as the Red Planet?",
            new String[]{"Venus", "Mars", "Jupiter", "Saturn"},
            1,
            "Science"
        ));
        
        questionList.add(new Question(
            "Who wrote 'Romeo and Juliet'?",
            new String[]{"Charles Dickens", "William Shakespeare", "Jane Austen", "Mark Twain"},
            1,
            "Literature"
        ));
        
        questionList.add(new Question(
            "What is the largest ocean on Earth?",
            new String[]{"Atlantic Ocean", "Indian Ocean", "Arctic Ocean", "Pacific Ocean"},
            3,
            "Geography"
        ));
        
        questionList.add(new Question(
            "Which element has the chemical symbol 'O'?",
            new String[]{"Gold", "Oxygen", "Osmium", "Oganesson"},
            1,
            "Science"
        ));
        
        // Adjust time based on difficulty
        switch (difficulty) {
            case "Easy": timePerQuestion = 20; break;
            case "Medium": timePerQuestion = 15; break;
            case "Hard": timePerQuestion = 10; break;
        }
        
        // Shuffle questions for variety
        Collections.shuffle(questionList);
        
        return questionList;
    }
    
    private void displayQuestion() {
        if (currentQuestionIndex >= questions.size()) {
            showResults();
            return;
        }
        
        Question currentQuestion = questions.get(currentQuestionIndex);
        questionLabel.setText((currentQuestionIndex + 1) + ". " + currentQuestion.getQuestionText());
        
        String[] options = currentQuestion.getOptions();
        for (int i = 0; i < 4; i++) {
            optionButtons[i].setText(options[i]);
            optionButtons[i].setDisable(false);
            optionButtons[i].setStyle("-fx-background-color: #ecf0f1; -fx-border-color: #bdc3c7; -fx-border-width: 2px;");
        }
        
        startTimer();
    }
    
    private void startTimer() {
        if (timer != null) {
            timer.stop();
        }
        
        timerProgress.setProgress(1.0);
        timerLabel.setText("Time: " + timePerQuestion + "s");
        
        timer = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(timerProgress.progressProperty(), 1.0)),
            new KeyFrame(Duration.seconds(timePerQuestion), 
                e -> {
                    timeExpired();
                }, 
                new KeyValue(timerProgress.progressProperty(), 0.0)
            )
        );
        
        timer.play();
    }
    
    private void checkAnswer(int selectedOption) {
        timer.stop();
        
        Question currentQuestion = questions.get(currentQuestionIndex);
        boolean isCorrect = (selectedOption == currentQuestion.getCorrectAnswerIndex());
        
        // Visual feedback
        if (isCorrect) {
            optionButtons[selectedOption].setStyle("-fx-background-color: #2ecc71; -fx-border-color: #27ae60; -fx-border-width: 2px;");
            score += 10;
            scoreLabel.setText("Score: " + score);
            // Play correct sound if available
            if (correctSound != null) {
                correctSound.stop();
                correctSound.play();
            }
        } else {
            optionButtons[selectedOption].setStyle("-fx-background-color: #e74c3c; -fx-border-color: #c0392b; -fx-border-width: 2px;");
            optionButtons[currentQuestion.getCorrectAnswerIndex()].setStyle("-fx-background-color: #2ecc71; -fx-border-color: #27ae60; -fx-border-width: 2px;");
            // Play wrong sound if available
            if (wrongSound != null) {
                wrongSound.stop();
                wrongSound.play();
            }
        }
        
        // Disable buttons after selection
        for (Button button : optionButtons) {
            button.setDisable(true);
        }
        
        // Move to next question after a delay
        PauseTransition delay = new PauseTransition(Duration.seconds(1.5));
        delay.setOnFinished(e -> {
            currentQuestionIndex++;
            displayQuestion();
        });
        delay.play();
    }
    
    private void timeExpired() {
        // Play timeout sound if available
        if (timeoutSound != null) {
            timeoutSound.stop();
            timeoutSound.play();
        }
        
        // Visual indication that time expired
        questionLabel.setText("Time's up! " + questionLabel.getText());
        timerLabel.setText("Time: 0s");
        
        // Show correct answer
        Question currentQuestion = questions.get(currentQuestionIndex);
        optionButtons[currentQuestion.getCorrectAnswerIndex()].setStyle("-fx-background-color: #2ecc71; -fx-border-color: #27ae60; -fx-border-width: 2px;");
        
        // Disable buttons
        for (Button button : optionButtons) {
            button.setDisable(true);
        }
        
        // Move to next question after a delay
        PauseTransition delay = new PauseTransition(Duration.seconds(1.5));
        delay.setOnFinished(e -> {
            currentQuestionIndex++;
            displayQuestion();
        });
        delay.play();
    }
    
    private void showResults() {
        primaryStage.setScene(resultsScene);
        
        String results = "Your final score: " + score + "/" + (questions.size() * 10) + 
                       "\nYou answered " + (score / 10) + " out of " + questions.size() + " questions correctly.";
        
        resultsText.setText(results);
    }
    
    public static void main(String[] args) {
        launch(args);
    }
    
    // Inner class to represent a quiz question
    class Question {
        private String questionText;
        private String[] options;
        private int correctAnswerIndex;
        private String category;
        
        public Question(String questionText, String[] options, int correctAnswerIndex, String category) {
            this.questionText = questionText;
            this.options = options;
            this.correctAnswerIndex = correctAnswerIndex;
            this.category = category;
        }
        
        public String getQuestionText() { return questionText; }
        public String[] getOptions() { return options; }
        public int getCorrectAnswerIndex() { return correctAnswerIndex; }
        public String getCategory() { return category; }
    }
}