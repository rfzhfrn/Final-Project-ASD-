package FinalProjectASD;

import javax.swing.*;
import javax.sound.sampled.*;
import java.awt.*;
import java.util.*;
import java.util.List;

// Node Class - untuk linked list board
class BoardNode {
    int number;
    BoardNode next;
    BoardNode prev;
    
    public BoardNode(int number) {
        this.number = number;
        this.next = null;
        this.prev = null;
    }
}

// Player Class
class Player {
    String name;
    int position;
    Color color;
    List<Integer> steps; // Menyimpan setiap langkah
    
    public Player(String name, Color color) {
        this.name = name;
        this.position = 1;
        this.color = color;
        this.steps = new ArrayList<>();
        this.steps.add(1); // Posisi awal
    }
    
    public void addStep(int newPosition) {
        steps.add(newPosition);
    }
}

// Queue untuk player
class PlayerQueue {
    private LinkedList<Player> queue;
    
    public PlayerQueue() {
        queue = new LinkedList<>();
    }
    
    public void enqueue(Player player) {
        queue.addLast(player);
    }
    
    public Player dequeue() {
        if (!isEmpty()) {
            return queue.removeFirst();
        }
        return null;
    }
    
    public Player peek() {
        if (!isEmpty()) {
            return queue.getFirst();
        }
        return null;
    }
    
    public boolean isEmpty() {
        return queue.isEmpty();
    }
    
    public void rotate() {
        if (!isEmpty()) {
            Player player = dequeue();
            enqueue(player);
        }
    }
    
    public List<Player> getAllPlayers() {
        return new ArrayList<>(queue);
    }
}

// Sound Manager dengan beep sederhana
class SoundManager {
    private boolean enabled = true;
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    public boolean isEnabled() {
        return enabled;
    }
    
    public void playSound(String type) {
        if (!enabled) return;
        
        new Thread(() -> {
            try {
                int frequency = 440;
                int duration = 100;
                
                switch(type) {
                    case "move":
                        frequency = 523; // C
                        duration = 80;
                        break;
                    case "backward":
                        frequency = 330; // E
                        duration = 120;
                        break;
                    case "ladder":
                        frequency = 659; // E
                        duration = 150;
                        playBeep(659, 100);
                        Thread.sleep(50);
                        playBeep(784, 150);
                        return;
                    case "snake":
                        frequency = 392; // G
                        duration = 200;
                        playBeep(392, 100);
                        Thread.sleep(50);
                        playBeep(330, 150);
                        return;
                    case "win":
                        playBeep(523, 100);
                        Thread.sleep(50);
                        playBeep(659, 100);
                        Thread.sleep(50);
                        playBeep(784, 200);
                        return;
                }
                
                playBeep(frequency, duration);
            } catch (Exception e) {
                // Silent fail
            }
        }).start();
    }
    
    private void playBeep(int frequency, int duration) {
        try {
            AudioFormat af = new AudioFormat(8000f, 8, 1, true, false);
            SourceDataLine sdl = AudioSystem.getSourceDataLine(af);
            sdl.open(af);
            sdl.start();
            
            byte[] buf = new byte[1];
            for (int i = 0; i < duration * 8; i++) {
                double angle = i / (8000f / frequency) * 2.0 * Math.PI;
                buf[0] = (byte) (Math.sin(angle) * 80.0);
                sdl.write(buf, 0, 1);
            }
            
            sdl.drain();
            sdl.stop();
            sdl.close();
        } catch (Exception e) {
            // Silent fail
        }
    }
}

// Main Game
public class UlarTanggaGame extends JFrame {
    private static final int BOARD_SIZE = 8;
    private static final int TOTAL_CELLS = 64;
    
    private BoardNode headNode;
    private Map<Integer, Integer> snakes;
    private Map<Integer, Integer> ladders;
    private List<Player> allPlayers;
    private PlayerQueue playerQueue;
    private Player currentPlayer;
    private SoundManager soundManager;
    
    private JPanel boardPanel;
    private JPanel sidePanel;
    private JButton rollDiceButton;
    private JLabel currentPlayerLabel;
    private JPanel dicePanel;
    private JLabel diceValueLabel;
    private JPanel playersListPanel;
    
    private int currentDiceValue = 0;
    private String currentDiceColor = "green";
    private boolean isRolling = false;
    private boolean isMoving = false;
    
    private Color[] playerColors = {
        new Color(255, 105, 180), // Pink
        new Color(65, 105, 225),  // Royal Blue
        new Color(50, 205, 50),   // Lime Green
        new Color(255, 215, 0),   // Gold
        new Color(255, 99, 71),   // Tomato
        new Color(147, 112, 219), // Purple
        new Color(0, 206, 209),   // Turquoise
        new Color(255, 165, 0)    // Orange
    };
    
    public UlarTanggaGame() {
        setTitle("🐍 Permainan Ular Tangga 🪜");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        
        soundManager = new SoundManager();
        createLinkedListBoard();
        initializeSnakesAndLadders();
        showSetupDialog();
    }
    
    // Membuat linked list untuk board (64 node)
    private void createLinkedListBoard() {
        headNode = new BoardNode(1);
        BoardNode current = headNode;
        
        for (int i = 2; i <= TOTAL_CELLS; i++) {
            BoardNode newNode = new BoardNode(i);
            current.next = newNode;
            newNode.prev = current;
            current = newNode;
        }
    }
    
    private void initializeSnakesAndLadders() {
        snakes = new HashMap<>();
        // Ular (dari atas ke bawah)
        snakes.put(62, 18);
        snakes.put(54, 31);
        snakes.put(48, 26);
        snakes.put(36, 6);
        snakes.put(32, 10);
        
        ladders = new HashMap<>();
        // Tangga (dari bawah ke atas)
        ladders.put(3, 22);
        ladders.put(8, 30);
        ladders.put(20, 41);
        ladders.put(28, 50);
        ladders.put(43, 57);
    }
    
    private void showSetupDialog() {
        JDialog setupDialog = new JDialog(this, "Setup Permainan", true);
        setupDialog.setSize(450, 400);
        setupDialog.setLocationRelativeTo(this);
        setupDialog.setLayout(new BorderLayout(10, 10));
        
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        mainPanel.setBackground(new Color(240, 248, 255));
        
        JLabel titleLabel = new JLabel("🐍 ULAR TANGGA 🪜");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 32));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        titleLabel.setForeground(new Color(72, 61, 139));
        
        JLabel subtitle = new JLabel("Petualangan 8x8");
        subtitle.setFont(new Font("Arial", Font.ITALIC, 16));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setForeground(new Color(100, 100, 100));
        
        JPanel numPlayerPanel = new JPanel();
        numPlayerPanel.setBackground(new Color(240, 248, 255));
        JLabel numPlayerLabel = new JLabel("Jumlah Pemain (2-6): ");
        numPlayerLabel.setFont(new Font("Arial", Font.BOLD, 14));
        
        SpinnerNumberModel spinnerModel = new SpinnerNumberModel(2, 2, 6, 1);
        JSpinner numPlayerSpinner = new JSpinner(spinnerModel);
        numPlayerSpinner.setFont(new Font("Arial", Font.PLAIN, 16));
        ((JSpinner.DefaultEditor) numPlayerSpinner.getEditor()).getTextField().setHorizontalAlignment(JTextField.CENTER);
        
        numPlayerPanel.add(numPlayerLabel);
        numPlayerPanel.add(numPlayerSpinner);
        
        JPanel namesPanel = new JPanel();
        namesPanel.setLayout(new BoxLayout(namesPanel, BoxLayout.Y_AXIS));
        namesPanel.setBackground(new Color(240, 248, 255));
        
        JTextField[] nameFields = new JTextField[6];
        for (int i = 0; i < 6; i++) {
            nameFields[i] = new JTextField(15);
            nameFields[i].setFont(new Font("Arial", Font.PLAIN, 14));
        }
        
        numPlayerSpinner.addChangeListener(e -> {
            int num = (Integer) numPlayerSpinner.getValue();
            namesPanel.removeAll();
            
            for (int i = 0; i < num; i++) {
                JPanel playerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
                playerPanel.setBackground(new Color(240, 248, 255));
                
                JPanel colorBox = new JPanel();
                colorBox.setPreferredSize(new Dimension(20, 20));
                colorBox.setBackground(playerColors[i]);
                colorBox.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
                
                JLabel label = new JLabel("Pemain " + (i + 1) + ": ");
                label.setFont(new Font("Arial", Font.BOLD, 13));
                
                playerPanel.add(colorBox);
                playerPanel.add(label);
                playerPanel.add(nameFields[i]);
                namesPanel.add(playerPanel);
            }
            
            namesPanel.revalidate();
            namesPanel.repaint();
        });
        
        // Trigger initial display
        numPlayerSpinner.setValue(2);
        
        JButton startButton = new JButton("🎮 MULAI PERMAINAN");
        startButton.setFont(new Font("Arial", Font.BOLD, 18));
        startButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        startButton.setBackground(new Color(34, 139, 34));
        startButton.setForeground(Color.WHITE);
        startButton.setFocusPainted(false);
        startButton.setBorderPainted(false);
        startButton.setPreferredSize(new Dimension(250, 50));
        
        startButton.addActionListener(e -> {
            int numPlayers = (Integer) numPlayerSpinner.getValue();
            String[] names = new String[numPlayers];
            
            for (int i = 0; i < numPlayers; i++) {
                String name = nameFields[i].getText().trim();
                if (name.isEmpty()) {
                    name = "Pemain " + (i + 1);
                }
                names[i] = name;
            }
            
            setupDialog.dispose();
            initializeGame(names);
        });
        
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(subtitle);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        mainPanel.add(numPlayerPanel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        
        JScrollPane scrollPane = new JScrollPane(namesPanel);
        scrollPane.setPreferredSize(new Dimension(400, 150));
        scrollPane.setBorder(null);
        mainPanel.add(scrollPane);
        
        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        mainPanel.add(startButton);
        
        setupDialog.add(mainPanel, BorderLayout.CENTER);
        setupDialog.setVisible(true);
    }
    
    private void initializeGame(String[] playerNames) {
        allPlayers = new ArrayList<>();
        playerQueue = new PlayerQueue();
        
        for (int i = 0; i < playerNames.length; i++) {
            Player player = new Player(playerNames[i], playerColors[i]);
            allPlayers.add(player);
            playerQueue.enqueue(player);
        }
        
        currentPlayer = playerQueue.peek();
        setupGameUI();
        setVisible(true);
    }
    
    private void setupGameUI() {
        getContentPane().setBackground(new Color(139, 69, 19));
        setLayout(new BorderLayout(15, 15));
        
        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(255, 248, 220));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        
        JLabel titleLabel = new JLabel("🐍 ULAR TANGGA - PETUALANGAN 8x8 🪜");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(new Color(139, 69, 19));
        
        JButton soundButton = new JButton(soundManager.isEnabled() ? "🔊" : "🔇");
        soundButton.setFont(new Font("Arial", Font.PLAIN, 24));
        soundButton.setFocusPainted(false);
        soundButton.addActionListener(e -> {
            soundManager.setEnabled(!soundManager.isEnabled());
            soundButton.setText(soundManager.isEnabled() ? "🔊" : "🔇");
        });
        
        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(soundButton, BorderLayout.EAST);
        
        // Board
        boardPanel = new JPanel(new GridLayout(BOARD_SIZE, BOARD_SIZE, 3, 3));
        boardPanel.setBackground(Color.BLACK);
        boardPanel.setBorder(BorderFactory.createLineBorder(new Color(101, 67, 33), 5));
        drawBoard();
        
        JPanel boardContainer = new JPanel(new GridBagLayout());
        boardContainer.setBackground(new Color(139, 69, 19));
        boardContainer.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 0));
        boardContainer.add(boardPanel);
        
        // Side Panel
        setupSidePanel();
        
        add(headerPanel, BorderLayout.NORTH);
        add(boardContainer, BorderLayout.CENTER);
        add(sidePanel, BorderLayout.EAST);
    }
    
    private void drawBoard() {
        boardPanel.removeAll();
        
        // Start dari kiri bawah, zig-zag seperti ular
        for (int row = BOARD_SIZE - 1; row >= 0; row--) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                int cellNum;
                if ((BOARD_SIZE - 1 - row) % 2 == 0) {
                    // Baris genap: kiri ke kanan
                    cellNum = (BOARD_SIZE - 1 - row) * BOARD_SIZE + col + 1;
                } else {
                    // Baris ganjil: kanan ke kiri
                    cellNum = (BOARD_SIZE - 1 - row) * BOARD_SIZE + (BOARD_SIZE - col);
                }
                
                JPanel cell = new JPanel(new BorderLayout());
                
                // Warna bergantian
                if (cellNum % 2 == 0) {
                    cell.setBackground(new Color(144, 238, 144));
                } else {
                    cell.setBackground(new Color(60, 179, 113));
                }
                
                // Highlight start dan finish
                if (cellNum == 1) {
                    cell.setBackground(new Color(255, 215, 0));
                } else if (cellNum == 64) {
                    cell.setBackground(new Color(255, 69, 0));
                }
                
                // Number
                JLabel numLabel = new JLabel(String.valueOf(cellNum));
                numLabel.setFont(new Font("Arial", Font.BOLD, 16));
                numLabel.setForeground(new Color(0, 0, 139));
                numLabel.setHorizontalAlignment(SwingConstants.CENTER);
                cell.add(numLabel, BorderLayout.NORTH);
                
                // Icon (Snake/Ladder)
                JLabel iconLabel = new JLabel("", SwingConstants.CENTER);
                iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
                
                if (snakes.containsKey(cellNum)) {
                    iconLabel.setText("🐍");
                } else if (ladders.containsKey(cellNum)) {
                    iconLabel.setText("🪜");
                }
                
                cell.add(iconLabel, BorderLayout.CENTER);
                
                // Players on cell
                JPanel playersPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 2, 2));
                playersPanel.setOpaque(false);
                
                for (Player p : allPlayers) {
                    if (p.position == cellNum) {
                        JPanel dot = new JPanel();
                        dot.setPreferredSize(new Dimension(12, 12));
                        dot.setBackground(p.color);
                        dot.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
                        playersPanel.add(dot);
                    }
                }
                
                cell.add(playersPanel, BorderLayout.SOUTH);
                boardPanel.add(cell);
            }
        }
        
        boardPanel.revalidate();
        boardPanel.repaint();
    }
    
    private void setupSidePanel() {
        sidePanel = new JPanel();
        sidePanel.setLayout(new BoxLayout(sidePanel, BoxLayout.Y_AXIS));
        sidePanel.setBackground(new Color(139, 69, 19));
        sidePanel.setPreferredSize(new Dimension(280, 0));
        sidePanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        
        // Current Player Panel
        JPanel currentPlayerPanel = new JPanel();
        currentPlayerPanel.setLayout(new BoxLayout(currentPlayerPanel, BoxLayout.Y_AXIS));
        currentPlayerPanel.setBackground(Color.WHITE);
        currentPlayerPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        currentPlayerPanel.setMaximumSize(new Dimension(280, 100));
        
        JLabel cpLabel = new JLabel("⭐ Giliran Sekarang ⭐");
        cpLabel.setFont(new Font("Arial", Font.BOLD, 16));
        cpLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        currentPlayerLabel = new JLabel(currentPlayer.name);
        currentPlayerLabel.setFont(new Font("Arial", Font.BOLD, 22));
        currentPlayerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        currentPlayerLabel.setOpaque(true);
        currentPlayerLabel.setBackground(currentPlayer.color);
        currentPlayerLabel.setForeground(Color.WHITE);
        currentPlayerLabel.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        
        currentPlayerPanel.add(cpLabel);
        currentPlayerPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        currentPlayerPanel.add(currentPlayerLabel);
        
        // Dice Panel
        dicePanel = new JPanel();
        dicePanel.setLayout(new BoxLayout(dicePanel, BoxLayout.Y_AXIS));
        dicePanel.setBackground(Color.WHITE);
        dicePanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        dicePanel.setMaximumSize(new Dimension(280, 160));
        dicePanel.setVisible(false);
        
        JLabel diceTitle = new JLabel("🎲 Dadu 🎲");
        diceTitle.setFont(new Font("Arial", Font.BOLD, 16));
        diceTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        diceValueLabel = new JLabel("?");
        diceValueLabel.setFont(new Font("Arial", Font.BOLD, 64));
        diceValueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        diceValueLabel.setOpaque(true);
        diceValueLabel.setBackground(new Color(34, 139, 34));
        diceValueLabel.setForeground(Color.WHITE);
        diceValueLabel.setPreferredSize(new Dimension(90, 90));
        diceValueLabel.setHorizontalAlignment(SwingConstants.CENTER);
        diceValueLabel.setBorder(BorderFactory.createLineBorder(Color.BLACK, 3));
        
        dicePanel.add(diceTitle);
        dicePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        dicePanel.add(diceValueLabel);
        
        // Roll Button
        rollDiceButton = new JButton("🎲 LEMPAR DADU");
        rollDiceButton.setFont(new Font("Arial", Font.BOLD, 16));
        rollDiceButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        rollDiceButton.setBackground(new Color(255, 140, 0));
        rollDiceButton.setForeground(Color.WHITE);
        rollDiceButton.setFocusPainted(false);
        rollDiceButton.setMaximumSize(new Dimension(260, 55));
        rollDiceButton.addActionListener(e -> rollDice());
        
        // Players List
        JPanel playersPanel = new JPanel();
        playersPanel.setLayout(new BoxLayout(playersPanel, BoxLayout.Y_AXIS));
        playersPanel.setBackground(Color.WHITE);
        playersPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        playersPanel.setMaximumSize(new Dimension(280, 350));
        
        JLabel playersTitle = new JLabel("👥 Daftar Pemain");
        playersTitle.setFont(new Font("Arial", Font.BOLD, 16));
        
        playersListPanel = new JPanel();
        playersListPanel.setLayout(new BoxLayout(playersListPanel, BoxLayout.Y_AXIS));
        playersListPanel.setBackground(Color.WHITE);
        updatePlayersList();
        
        playersPanel.add(playersTitle);
        playersPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        playersPanel.add(playersListPanel);
        
        sidePanel.add(currentPlayerPanel);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        sidePanel.add(dicePanel);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        sidePanel.add(rollDiceButton);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        sidePanel.add(playersPanel);
    }
    
    private void updatePlayersList() {
        playersListPanel.removeAll();
        
        for (Player p : allPlayers) {
            JPanel pPanel = new JPanel(new BorderLayout(8, 0));
            pPanel.setMaximumSize(new Dimension(250, 35));
            pPanel.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
            
            if (p == currentPlayer) {
                pPanel.setBackground(new Color(255, 255, 200));
            } else {
                pPanel.setBackground(new Color(245, 245, 245));
            }
            
            JPanel colorBox = new JPanel();
            colorBox.setPreferredSize(new Dimension(20, 20));
            colorBox.setBackground(p.color);
            colorBox.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 2));
            
            JLabel nameLabel = new JLabel(p.name);
            nameLabel.setFont(new Font("Arial", Font.BOLD, 13));
            
            JLabel posLabel = new JLabel("Pos: " + p.position);
            posLabel.setFont(new Font("Arial", Font.BOLD, 13));
            posLabel.setForeground(new Color(0, 100, 0));
            
            pPanel.add(colorBox, BorderLayout.WEST);
            pPanel.add(nameLabel, BorderLayout.CENTER);
            pPanel.add(posLabel, BorderLayout.EAST);
            
            playersListPanel.add(pPanel);
            playersListPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        
        playersListPanel.revalidate();
        playersListPanel.repaint();
    }
    
    private void rollDice() {
        if (isRolling || isMoving) return;
        
        isRolling = true;
        rollDiceButton.setEnabled(false);
        dicePanel.setVisible(true);
        
        // Animasi roll dadu
        javax.swing.Timer rollTimer = new javax.swing.Timer(100, null);
        final int[] count = {0};
        
        rollTimer.addActionListener(e -> {
            currentDiceValue = (int) (Math.random() * 6) + 1;
            diceValueLabel.setText(String.valueOf(currentDiceValue));
            count[0]++;
            
            if (count[0] >= 12) {
                rollTimer.stop();
                finishRoll();
            }
        });
        
        rollTimer.start();
    }
    
    private void finishRoll() {
        // Determine final value and color
        currentDiceValue = (int) (Math.random() * 6) + 1;
        double rand = Math.random();
        currentDiceColor = (rand < 0.7) ? "green" : "red";
        
        diceValueLabel.setText(String.valueOf(currentDiceValue));
        
        if (currentDiceColor.equals("green")) {
            diceValueLabel.setBackground(new Color(34, 139, 34));
        } else {
            diceValueLabel.setBackground(new Color(220, 20, 60));
        }
        
        isRolling = false;
        
        javax.swing.Timer delayTimer = new javax.swing.Timer(700, e -> {
            movePlayer();
        });
        delayTimer.setRepeats(false);
        delayTimer.start();
    }
    
    private void movePlayer() {
        isMoving = true;
        
        // Dadu 5 = jalan 2x
        final int steps = currentDiceValue == 5 && currentDiceColor.equals("green") 
            ? currentDiceValue * 2 
            : currentDiceValue;
        
        final int direction = currentDiceColor.equals("green") ? 1 : -1;
        
        final int[] stepsTaken = {0};
        final int[] currentPos = {currentPlayer.position};
        
        javax.swing.Timer moveTimer = new javax.swing.Timer(350, null);
        moveTimer.addActionListener(e -> {
            if (stepsTaken[0] < steps) {
                currentPos[0] += direction;
                
                // Boundary check
                if (currentPos[0] < 1) {
                    currentPos[0] = 1;
                    moveTimer.stop();
                    finishMovement(currentPos[0]);
                    return;
                }
                if (currentPos[0] > TOTAL_CELLS) {
                    currentPos[0] = currentPlayer.position;
                    moveTimer.stop();
                    finishMovement(currentPos[0]);
                    return;
                }
                
                currentPlayer.position = currentPos[0];
                currentPlayer.addStep(currentPos[0]);
                
                soundManager.playSound(currentDiceColor.equals("green") ? "move" : "backward");
                drawBoard();
                updatePlayersList();
                
                stepsTaken[0]++;
            } else {
                moveTimer.stop();
                checkSnakesAndLadders(currentPos[0]);
            }
        });
        
        moveTimer.start();
    }
    
    private void checkSnakesAndLadders(int position) {
        javax.swing.Timer delayTimer = new javax.swing.Timer(600, e -> {
            if (snakes.containsKey(position)) {
                int newPos = snakes.get(position);
                currentPlayer.position = newPos;
                currentPlayer.addStep(newPos);
                soundManager.playSound("snake");
                drawBoard();
                updatePlayersList();
                
                javax.swing.Timer t = new javax.swing.Timer(600, ev -> finishMovement(newPos));
                t.setRepeats(false);
                t.start();
            } else if (ladders.containsKey(position)) {
                int newPos = ladders.get(position);
                currentPlayer.position = newPos;
                currentPlayer.addStep(newPos);
                soundManager.playSound("ladder");
                drawBoard();
                updatePlayersList();
                
                javax.swing.Timer t = new javax.swing.Timer(600, ev -> finishMovement(newPos));
                t.setRepeats(false);
                t.start();
            } else {
                finishMovement(position);
            }
        });
        delayTimer.setRepeats(false);
        delayTimer.start();
    }
    
    private void finishMovement(int finalPos) {
        // Check winner
        if (finalPos >= TOTAL_CELLS) {
            soundManager.playSound("win");
            showWinnerDialog();
            return;
        }
        
        isMoving = false;
        dicePanel.setVisible(false);
        rollDiceButton.setEnabled(true);
        
        // Auto next player
        javax.swing.Timer nextTimer = new javax.swing.Timer(1200, e -> {
            nextPlayer();
        });
        nextTimer.setRepeats(false);
        nextTimer.start();
    }
    
    private void nextPlayer() {
        playerQueue.rotate();
        currentPlayer = playerQueue.peek();
        currentPlayerLabel.setText(currentPlayer.name);
        currentPlayerLabel.setBackground(currentPlayer.color);
        updatePlayersList();
    }
    
    private void showWinnerDialog() {
        JDialog winDialog = new JDialog(this, "🏆 PEMENANG! 🏆", true);
        winDialog.setSize(450, 350);
        winDialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(255, 215, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        
        JLabel trophy = new JLabel("🏆 SELAMAT! 🏆");
        trophy.setFont(new Font("Arial", Font.BOLD, 38));
        trophy.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel winnerName = new JLabel(currentPlayer.name);
        winnerName.setFont(new Font("Arial", Font.BOLD, 48));
        winnerName.setForeground(currentPlayer.color);
        winnerName.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel winText = new JLabel("MEMENANGKAN PERMAINAN!");
        winText.setFont(new Font("Arial", Font.BOLD, 24));
        winText.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel stepsText = new JLabel("Total Langkah: " + currentPlayer.steps.size());
        stepsText.setFont(new Font("Arial", Font.PLAIN, 18));
        stepsText.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JButton playAgain = new JButton("🎮 MAIN LAGI");
        playAgain.setFont(new Font("Arial", Font.BOLD, 20));
        playAgain.setAlignmentX(Component.CENTER_ALIGNMENT);
        playAgain.setBackground(new Color(34, 139, 34));
        playAgain.setForeground(Color.WHITE);
        playAgain.setFocusPainted(false);
        playAgain.setMaximumSize(new Dimension(220, 55));
        playAgain.addActionListener(e -> {
            winDialog.dispose();
            dispose();
            new UlarTanggaGame();
        });
        
        panel.add(trophy);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
        panel.add(winnerName);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(winText);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
        panel.add(stepsText);
        panel.add(Box.createRigidArea(new Dimension(0, 25)));
        panel.add(playAgain);
        
        winDialog.add(panel);
        winDialog.setVisible(true);
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new UlarTanggaGame();
        });
    }
}