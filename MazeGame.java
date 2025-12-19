package FinalProjectASD;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

// Kelas utama untuk menjalankan aplikasi
public class MazeGame {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Maze Generator & Solver");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new MazePanel());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}

// Enum untuk tipe cell
enum CellType {
    GRASS(1, new Color(144, 238, 144)),
    MUD(5, new Color(139, 90, 43)),
    WATER(10, new Color(100, 149, 237));
    
    final int cost;
    final Color color;
    
    CellType(int cost, Color color) {
        this.cost = cost;
        this.color = color;
    }
}

// Kelas untuk merepresentasikan sel dalam maze
class Cell {
    int row, col;
    boolean topWall = true;
    boolean rightWall = true;
    boolean bottomWall = true;
    boolean leftWall = true;
    boolean visited = false;
    CellType type = CellType.GRASS;
    
    Cell(int row, int col) {
        this.row = row;
        this.col = col;
    }
}

// Kelas untuk node dalam pathfinding
class PathNode implements Comparable<PathNode> {
    int row, col;
    int gCost; // cost dari start
    int hCost; // heuristic cost ke goal
    int fCost; // gCost + hCost
    PathNode parent;
    
    PathNode(int row, int col) {
        this.row = row;
        this.col = col;
    }
    
    @Override
    public int compareTo(PathNode other) {
        return Integer.compare(this.fCost, other.fCost);
    }
}

// Panel utama untuk menampilkan maze
class MazePanel extends JPanel {
    private static final int ROWS = 20;
    private static final int COLS = 20;
    private static final int CELL_SIZE = 25;
    private Cell[][] maze;
    private List<Cell> currentPath;
    private Set<Cell> visitedCells;
    private boolean showWeights = false;
    
    public MazePanel() {
        setPreferredSize(new Dimension(COLS * CELL_SIZE + 300, ROWS * CELL_SIZE + 100));
        setBackground(Color.WHITE);
        
        maze = new Cell[ROWS][COLS];
        currentPath = new ArrayList<>();
        visitedCells = new HashSet<>();
        
        initializeMaze();
        createControlPanel();
    }
    
    private void initializeMaze() {
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < COLS; j++) {
                maze[i][j] = new Cell(i, j);
            }
        }
    }
    
    private void createControlPanel() {
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new GridLayout(0, 1, 5, 5));
        
        JButton generateBtn = new JButton("Generate Maze (Prim's)");
        generateBtn.addActionListener(e -> {
            resetMaze();
            generateMazeWithPrims();
            repaint();
        });
        
        JButton bfsBtn = new JButton("Solve with BFS");
        bfsBtn.addActionListener(e -> {
            clearPath();
            solveBFS();
        });
        
        JButton dfsBtn = new JButton("Solve with DFS");
        dfsBtn.addActionListener(e -> {
            clearPath();
            solveDFS();
        });
        
        JButton addWeightsBtn = new JButton("Add Weighted Cells");
        addWeightsBtn.addActionListener(e -> {
            addWeightedCells();
            showWeights = true;
            repaint();
        });
        
        JButton dijkstraBtn = new JButton("Solve with Dijkstra");
        dijkstraBtn.addActionListener(e -> {
            clearPath();
            solveDijkstra();
        });
        
        JButton astarBtn = new JButton("Solve with A*");
        astarBtn.addActionListener(e -> {
            clearPath();
            solveAStar();
        });
        
        JButton resetBtn = new JButton("Reset");
        resetBtn.addActionListener(e -> {
            resetMaze();
            showWeights = false;
            repaint();
        });
        
        controlPanel.add(generateBtn);
        controlPanel.add(bfsBtn);
        controlPanel.add(dfsBtn);
        controlPanel.add(addWeightsBtn);
        controlPanel.add(dijkstraBtn);
        controlPanel.add(astarBtn);
        controlPanel.add(resetBtn);
        
        add(controlPanel);
    }
    
    private void resetMaze() {
        initializeMaze();
        clearPath();
    }
    
    private void clearPath() {
        currentPath.clear();
        visitedCells.clear();
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < COLS; j++) {
                maze[i][j].visited = false;
            }
        }
        repaint();
    }
    
    // Generate maze menggunakan Prim's Algorithm
    private void generateMazeWithPrims() {
        Random rand = new Random();
        List<Cell> walls = new ArrayList<>();
        
        // Mulai dari cell random
        Cell start = maze[rand.nextInt(ROWS)][rand.nextInt(COLS)];
        start.visited = true;
        
        // Tambahkan dinding cell awal ke list
        addWalls(start, walls);
        
        while (!walls.isEmpty()) {
            // Pilih dinding random
            Cell wall = walls.remove(rand.nextInt(walls.size()));
            
            // Cari cell yang belum dikunjungi
            List<Cell> unvisitedNeighbors = getUnvisitedNeighbors(wall);
            
            if (!unvisitedNeighbors.isEmpty()) {
                Cell next = unvisitedNeighbors.get(0);
                
                // Hapus dinding antara current dan next
                removeWall(wall, next);
                
                next.visited = true;
                addWalls(next, walls);
            }
        }
        
        // Reset visited untuk pathfinding
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < COLS; j++) {
                maze[i][j].visited = false;
            }
        }
    }
    
    private void addWalls(Cell cell, List<Cell> walls) {
        int[][] dirs = {{-1,0}, {1,0}, {0,-1}, {0,1}};
        for (int[] dir : dirs) {
            int newRow = cell.row + dir[0];
            int newCol = cell.col + dir[1];
            if (isValid(newRow, newCol) && !maze[newRow][newCol].visited) {
                walls.add(maze[newRow][newCol]);
            }
        }
    }
    
    private List<Cell> getUnvisitedNeighbors(Cell cell) {
        List<Cell> neighbors = new ArrayList<>();
        int[][] dirs = {{-1,0}, {1,0}, {0,-1}, {0,1}};
        for (int[] dir : dirs) {
            int newRow = cell.row + dir[0];
            int newCol = cell.col + dir[1];
            if (isValid(newRow, newCol) && !maze[newRow][newCol].visited) {
                neighbors.add(maze[newRow][newCol]);
            }
        }
        return neighbors;
    }
    
    private void removeWall(Cell current, Cell next) {
        int dx = next.col - current.col;
        int dy = next.row - current.row;
        
        if (dx == 1) {
            current.rightWall = false;
            next.leftWall = false;
        } else if (dx == -1) {
            current.leftWall = false;
            next.rightWall = false;
        } else if (dy == 1) {
            current.bottomWall = false;
            next.topWall = false;
        } else if (dy == -1) {
            current.topWall = false;
            next.bottomWall = false;
        }
    }
    
    private boolean isValid(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }
    
    private boolean canMove(Cell from, Cell to) {
        int dx = to.col - from.col;
        int dy = to.row - from.row;
        
        if (dx == 1) return !from.rightWall;
        if (dx == -1) return !from.leftWall;
        if (dy == 1) return !from.bottomWall;
        if (dy == -1) return !from.topWall;
        
        return false;
    }
    
    // BFS Algorithm
    private void solveBFS() {
        Queue<Cell> queue = new LinkedList<>();
        Map<Cell, Cell> parent = new HashMap<>();
        
        Cell start = maze[0][0];
        Cell goal = maze[ROWS-1][COLS-1];
        
        queue.offer(start);
        start.visited = true;
        visitedCells.add(start);
        
        boolean found = false;
        
        while (!queue.isEmpty() && !found) {
            Cell current = queue.poll();
            
            if (current == goal) {
                found = true;
                break;
            }
            
            List<Cell> neighbors = getValidNeighbors(current);
            for (Cell neighbor : neighbors) {
                if (!neighbor.visited) {
                    neighbor.visited = true;
                    visitedCells.add(neighbor);
                    parent.put(neighbor, current);
                    queue.offer(neighbor);
                }
            }
        }
        
        if (found) {
            reconstructPath(parent, start, goal);
        }
        
        repaint();
    }
    
    // DFS Algorithm
    private void solveDFS() {
        Cell start = maze[0][0];
        Cell goal = maze[ROWS-1][COLS-1];
        Map<Cell, Cell> parent = new HashMap<>();
        
        dfsHelper(start, goal, parent);
        reconstructPath(parent, start, goal);
        repaint();
    }
    
    private boolean dfsHelper(Cell current, Cell goal, Map<Cell, Cell> parent) {
        current.visited = true;
        visitedCells.add(current);
        
        if (current == goal) {
            return true;
        }
        
        List<Cell> neighbors = getValidNeighbors(current);
        for (Cell neighbor : neighbors) {
            if (!neighbor.visited) {
                parent.put(neighbor, current);
                if (dfsHelper(neighbor, goal, parent)) {
                    return true;
                }
            }
        }
        
        return false;
    }
    
    private List<Cell> getValidNeighbors(Cell cell) {
        List<Cell> neighbors = new ArrayList<>();
        int[][] dirs = {{-1,0}, {1,0}, {0,-1}, {0,1}};
        
        for (int[] dir : dirs) {
            int newRow = cell.row + dir[0];
            int newCol = cell.col + dir[1];
            if (isValid(newRow, newCol)) {
                Cell neighbor = maze[newRow][newCol];
                if (canMove(cell, neighbor)) {
                    neighbors.add(neighbor);
                }
            }
        }
        
        return neighbors;
    }
    
    private void reconstructPath(Map<Cell, Cell> parent, Cell start, Cell goal) {
        Cell current = goal;
        while (current != null && current != start) {
            currentPath.add(current);
            current = parent.get(current);
        }
        currentPath.add(start);
        Collections.reverse(currentPath);
    }
    
    // Tambahkan weighted cells
    private void addWeightedCells() {
        Random rand = new Random();
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < COLS; j++) {
                int r = rand.nextInt(100);
                if (r < 10) {
                    maze[i][j].type = CellType.WATER;
                } else if (r < 30) {
                    maze[i][j].type = CellType.MUD;
                } else {
                    maze[i][j].type = CellType.GRASS;
                }
            }
        }
        // Pastikan start dan goal adalah grass
        maze[0][0].type = CellType.GRASS;
        maze[ROWS-1][COLS-1].type = CellType.GRASS;
    }
    
    // Dijkstra's Algorithm
    private void solveDijkstra() {
        PriorityQueue<PathNode> pq = new PriorityQueue<>(Comparator.comparingInt(n -> n.gCost));
        Map<Cell, PathNode> nodes = new HashMap<>();
        Map<Cell, Cell> parent = new HashMap<>();
        
        Cell start = maze[0][0];
        Cell goal = maze[ROWS-1][COLS-1];
        
        PathNode startNode = new PathNode(start.row, start.col);
        startNode.gCost = 0;
        pq.offer(startNode);
        nodes.put(start, startNode);
        
        while (!pq.isEmpty()) {
            PathNode current = pq.poll();
            Cell currentCell = maze[current.row][current.col];
            
            if (currentCell.visited) continue;
            currentCell.visited = true;
            visitedCells.add(currentCell);
            
            if (currentCell == goal) {
                break;
            }
            
            List<Cell> neighbors = getValidNeighbors(currentCell);
            for (Cell neighbor : neighbors) {
                if (!neighbor.visited) {
                    int newCost = current.gCost + neighbor.type.cost;
                    PathNode neighborNode = nodes.get(neighbor);
                    
                    if (neighborNode == null || newCost < neighborNode.gCost) {
                        if (neighborNode == null) {
                            neighborNode = new PathNode(neighbor.row, neighbor.col);
                            nodes.put(neighbor, neighborNode);
                        }
                        neighborNode.gCost = newCost;
                        parent.put(neighbor, currentCell);
                        pq.offer(neighborNode);
                    }
                }
            }
        }
        
        reconstructPath(parent, start, goal);
        repaint();
    }
    
    // A* Algorithm
    private void solveAStar() {
        PriorityQueue<PathNode> pq = new PriorityQueue<>();
        Map<Cell, PathNode> nodes = new HashMap<>();
        Map<Cell, Cell> parent = new HashMap<>();
        
        Cell start = maze[0][0];
        Cell goal = maze[ROWS-1][COLS-1];
        
        PathNode startNode = new PathNode(start.row, start.col);
        startNode.gCost = 0;
        startNode.hCost = heuristic(start, goal);
        startNode.fCost = startNode.gCost + startNode.hCost;
        pq.offer(startNode);
        nodes.put(start, startNode);
        
        while (!pq.isEmpty()) {
            PathNode current = pq.poll();
            Cell currentCell = maze[current.row][current.col];
            
            if (currentCell.visited) continue;
            currentCell.visited = true;
            visitedCells.add(currentCell);
            
            if (currentCell == goal) {
                break;
            }
            
            List<Cell> neighbors = getValidNeighbors(currentCell);
            for (Cell neighbor : neighbors) {
                if (!neighbor.visited) {
                    int newGCost = current.gCost + neighbor.type.cost;
                    PathNode neighborNode = nodes.get(neighbor);
                    
                    if (neighborNode == null || newGCost < neighborNode.gCost) {
                        if (neighborNode == null) {
                            neighborNode = new PathNode(neighbor.row, neighbor.col);
                            nodes.put(neighbor, neighborNode);
                        }
                        neighborNode.gCost = newGCost;
                        neighborNode.hCost = heuristic(neighbor, goal);
                        neighborNode.fCost = neighborNode.gCost + neighborNode.hCost;
                        parent.put(neighbor, currentCell);
                        pq.offer(neighborNode);
                    }
                }
            }
        }
        
        reconstructPath(parent, start, goal);
        repaint();
    }
    
    private int heuristic(Cell a, Cell b) {
        return Math.abs(a.row - b.row) + Math.abs(a.col - b.col);
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // Gambar cells dengan warna berdasarkan tipe
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < COLS; j++) {
                int x = j * CELL_SIZE;
                int y = i * CELL_SIZE;
                
                Cell cell = maze[i][j];
                
                // Warna background
                if (showWeights) {
                    g2d.setColor(cell.type.color);
                    g2d.fillRect(x, y, CELL_SIZE, CELL_SIZE);
                }
                
                // Warna untuk visited cells
                if (visitedCells.contains(cell)) {
                    g2d.setColor(new Color(255, 255, 200, 150));
                    g2d.fillRect(x, y, CELL_SIZE, CELL_SIZE);
                }
                
                // Warna untuk path
                if (currentPath.contains(cell)) {
                    g2d.setColor(new Color(255, 100, 100));
                    g2d.fillRect(x, y, CELL_SIZE, CELL_SIZE);
                }
            }
        }
        
        // Gambar dinding
        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(2));
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < COLS; j++) {
                int x = j * CELL_SIZE;
                int y = i * CELL_SIZE;
                Cell cell = maze[i][j];
                
                if (cell.topWall) {
                    g2d.drawLine(x, y, x + CELL_SIZE, y);
                }
                if (cell.rightWall) {
                    g2d.drawLine(x + CELL_SIZE, y, x + CELL_SIZE, y + CELL_SIZE);
                }
                if (cell.bottomWall) {
                    g2d.drawLine(x, y + CELL_SIZE, x + CELL_SIZE, y + CELL_SIZE);
                }
                if (cell.leftWall) {
                    g2d.drawLine(x, y, x, y + CELL_SIZE);
                }
            }
        }
        
        // Gambar start dan goal
        g2d.setColor(Color.GREEN);
        g2d.fillOval(2, 2, CELL_SIZE - 4, CELL_SIZE - 4);
        
        g2d.setColor(Color.RED);
        g2d.fillOval((COLS-1) * CELL_SIZE + 2, (ROWS-1) * CELL_SIZE + 2, 
                     CELL_SIZE - 4, CELL_SIZE - 4);
        
        // Legend
        int legendX = COLS * CELL_SIZE + 20;
        int legendY = 20;
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        g2d.drawString("Legend:", legendX, legendY);
        
        legendY += 20;
        g2d.setColor(Color.GREEN);
        g2d.fillOval(legendX, legendY, 15, 15);
        g2d.setColor(Color.BLACK);
        g2d.drawString("Start", legendX + 20, legendY + 12);
        
        legendY += 25;
        g2d.setColor(Color.RED);
        g2d.fillOval(legendX, legendY, 15, 15);
        g2d.setColor(Color.BLACK);
        g2d.drawString("Goal", legendX + 20, legendY + 12);
        
        if (showWeights) {
            legendY += 30;
            g2d.setColor(CellType.GRASS.color);
            g2d.fillRect(legendX, legendY, 15, 15);
            g2d.setColor(Color.BLACK);
            g2d.drawString("Grass (1)", legendX + 20, legendY + 12);
            
            legendY += 25;
            g2d.setColor(CellType.MUD.color);
            g2d.fillRect(legendX, legendY, 15, 15);
            g2d.setColor(Color.BLACK);
            g2d.drawString("Mud (5)", legendX + 20, legendY + 12);
            
            legendY += 25;
            g2d.setColor(CellType.WATER.color);
            g2d.fillRect(legendX, legendY, 15, 15);
            g2d.setColor(Color.BLACK);
            g2d.drawString("Water (10)", legendX + 20, legendY + 12);
        }
    }
}