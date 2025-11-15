package org.example;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URL;
import java.util.Date;

// Главный класс приложения для загрузки музыки
class MainActivity extends JFrame {
    private JButton btnDownload;
    private JLabel lbDownload;
    private JProgressBar progressBar;
    private JTextField textFieldUrl;
    private JTextField textFieldSavePath;
    private JButton btnBrowse;
    private JTabbedPane tabbedPane;
    private JList<String> downloadList;
    private DefaultListModel<String> listModel;

    private boolean isDownloading = false;
    private Thread downloadThread;

    public MainActivity() {
        super("Music Downloader App");
        setupUI();
        setupListeners();
    }

    private void setupUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 400);
        setLocationRelativeTo(null);

        // Создаем панель вкладок
        tabbedPane = new JTabbedPane();

        // Вкладка загрузки
        tabbedPane.addTab("Загрузка", createDownloadPanel());

        // Вкладка истории загрузок
        tabbedPane.addTab("История", createHistoryPanel());

        getContentPane().add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createDownloadPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Панель для ввода URL
        JPanel urlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        urlPanel.add(new JLabel("URL файла:"));
        textFieldUrl = new JTextField(30);
        textFieldUrl.setText("https://example.com/audio.mp3");
        urlPanel.add(textFieldUrl);

        // Панель для пути сохранения
        JPanel pathPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pathPanel.add(new JLabel("Путь сохранения:"));
        textFieldSavePath = new JTextField(25);
        textFieldSavePath.setText("audio.mp3");
        pathPanel.add(textFieldSavePath);

        btnBrowse = new JButton("Обзор");
        pathPanel.add(btnBrowse);

        // Кнопка загрузки
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnDownload = new JButton("Скачать");
        btnDownload.setPreferredSize(new Dimension(120, 30));
        buttonPanel.add(btnDownload);

        // Панель прогресса
        JPanel progressPanel = new JPanel(new BorderLayout(10, 10));
        lbDownload = new JLabel(" ");
        lbDownload.setPreferredSize(new Dimension(400, 20));
        progressBar = new JProgressBar(0, 100);
        progressBar.setVisible(false);
        progressBar.setPreferredSize(new Dimension(400, 20));

        progressPanel.add(lbDownload, BorderLayout.NORTH);
        progressPanel.add(progressBar, BorderLayout.CENTER);

        // Добавляем все панели
        panel.add(urlPanel);
        panel.add(Box.createVerticalStrut(10));
        panel.add(pathPanel);
        panel.add(Box.createVerticalStrut(20));
        panel.add(buttonPanel);
        panel.add(Box.createVerticalStrut(20));
        panel.add(progressPanel);

        return panel;
    }

    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        listModel = new DefaultListModel<>();
        downloadList = new JList<>(listModel);

        JScrollPane scrollPane = new JScrollPane(downloadList);
        panel.add(scrollPane, BorderLayout.CENTER);

        // Кнопка очистки истории
        JButton clearButton = new JButton("Очистить историю");
        panel.add(clearButton, BorderLayout.SOUTH);

        clearButton.addActionListener(e -> listModel.clear());

        return panel;
    }

    private void setupListeners() {
        btnDownload.addActionListener(e -> {
            if (isDownloading) {
                cancelDownload();
            } else {
                startDownload();
            }
        });

        btnBrowse.addActionListener(e -> chooseSavePath());
    }

    private void chooseSavePath() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Выберите место сохранения");
        fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);

        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            textFieldSavePath.setText(fileChooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void startDownload() {
        String url = textFieldUrl.getText().trim();
        String savePath = textFieldSavePath.getText().trim();

        if (url.isEmpty() || savePath.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Заполните все поля", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }

        isDownloading = true;
        btnDownload.setText("Отмена");
        lbDownload.setText("Начинаем загрузку...");
        progressBar.setVisible(true);
        progressBar.setIndeterminate(true);

        downloadThread = new Thread(() -> {
            try {
                SwingUtilities.invokeLater(() -> {
                    lbDownload.setText("Идет загрузка...");
                    progressBar.setIndeterminate(false);
                    progressBar.setValue(0);
                });

                // Скачиваем файл напрямую (без парсинга)
                downloadFile(url, savePath, progress -> {
                    SwingUtilities.invokeLater(() -> {
                        progressBar.setValue((int) (progress * 100));
                    });
                });

                SwingUtilities.invokeLater(() -> {
                    downloadCompleted(true, "Скачивание завершено!");
                    // Добавляем в историю
                    listModel.addElement(new Date() + ": " + savePath);
                });

            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    downloadCompleted(false, "Ошибка: " + e.getMessage());
                });
            }
        });
        downloadThread.start();
    }

    private void cancelDownload() {
        if (downloadThread != null) {
            downloadThread.interrupt();
        }
        isDownloading = false;
        btnDownload.setText("Скачать");
        progressBar.setVisible(false);
        lbDownload.setText("Скачивание отменено");
    }

    private void downloadCompleted(boolean success, String message) {
        isDownloading = false;
        btnDownload.setText("Скачать");
        progressBar.setVisible(false);
        lbDownload.setText(message);

        if (success) {
            JOptionPane.showMessageDialog(this, message, "Успех", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void downloadFile(String url, String outputPath, ProgressCallback onProgress) throws IOException {
        BufferedInputStream inputStream = null;
        FileOutputStream outputStream = null;

        try {
            URL connectionUrl = new URL(url);
            java.net.URLConnection connection = connectionUrl.openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(30000);
            long contentLength = connection.getContentLengthLong();

            inputStream = new BufferedInputStream(connection.getInputStream());
            outputStream = new FileOutputStream(outputPath);

            byte[] buffer = new byte[1024 * 8];
            long totalBytesRead = 0;
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                // Проверяем не прерван ли поток
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedIOException("Download cancelled");
                }

                outputStream.write(buffer, 0, bytesRead);
                totalBytesRead += bytesRead;

                // Обновляем прогресс если известен размер файла
                if (contentLength > 0) {
                    double progress = (double) totalBytesRead / contentLength;
                    if (onProgress != null) {
                        onProgress.onProgress(Math.max(0.0, Math.min(1.0, progress)));
                    }
                }
            }
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (outputStream != null) {
                try {
                    outputStream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    // Интерфейс для callback прогресса
    interface ProgressCallback {
        void onProgress(double progress);
    }

    public static void main(String[] args) {
        // Устанавливаем системный look and feel - ИСПРАВЛЕННАЯ СТРОКА
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {
            MainActivity mainActivity = new MainActivity();
            mainActivity.setVisible(true);
        });
    }
}

// Собственное исключение для отрицательных чисел
class NegativeNumberException extends Exception {
    public NegativeNumberException(String message) {
        super(message);
    }
}

// Функция, которая проверяет число и бросает исключение
class NumberProcessor {
    public static void processNumber(int number) throws NegativeNumberException {
        if (number < 0) {
            throw new NegativeNumberException("Число " + number + " является отрицательным. Допустимы только положительные числа!");
        }
        System.out.println("Обработка числа: " + number);
    }

    public static void main(String[] args) {
        int[] numbers = {5, -2, 10, -8}; // Тестовые данные

        for (int number : numbers) {
            try {
                processNumber(number);
            } catch (NegativeNumberException e) {
                System.out.println("Ошибка: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Неизвестная ошибка: " + e.getMessage());
            }
        }
    }
}