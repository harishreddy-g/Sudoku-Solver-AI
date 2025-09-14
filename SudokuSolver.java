import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.Random;

/**
 * A console-based Sudoku solver using a Genetic Algorithm with Local Search.
 * This version removes all Swing GUI components for command-line execution.
 */
public class SudokuSolver {

    private static final int GRID_SIZE = 9;
    private final Random random = new Random();

    // A simple record to hold cell coordinates, avoiding AWT dependency (java.awt.Point).
    private record Cell(int row, int col) {}

    /**
     * Prints the Sudoku grid to the console with separators for 3x3 boxes.
     * @param grid The 9x9 integer array representing the Sudoku puzzle.
     */
    public void printGrid(int[][] grid) {
        for (int i = 0; i < GRID_SIZE; i++) {
            if (i > 0 && i % 3 == 0) {
                System.out.println("---------------------");
            }
            for (int j = 0; j < GRID_SIZE; j++) {
                if (j > 0 && j % 3 == 0) {
                    System.out.print("| ");
                }
                System.out.print(grid[i][j] == 0 ? ". " : grid[i][j] + " ");
            }
            System.out.println();
        }
    }

    // --- GENETIC ALGORITHM LOGIC ---

    /**
     * Calculates the fitness of a grid. The score is the number of duplicates
     * in all rows and columns. A score of 0 means the puzzle is solved.
     */
    private int calculateFitness(int[][] grid) {
        int score = 0;
        Set<Integer> set = new HashSet<>();
        // Row check
        for (int i = 0; i < GRID_SIZE; i++) {
            set.clear();
            for (int j = 0; j < GRID_SIZE; j++) {
                set.add(grid[i][j]);
            }
            score += GRID_SIZE - set.size();
        }
        // Column check
        for (int j = 0; j < GRID_SIZE; j++) {
            set.clear();
            for (int i = 0; i < GRID_SIZE; i++) {
                set.add(grid[i][j]);
            }
            score += GRID_SIZE - set.size();
        }
        return score;
    }

    /**
     * Creates a deep copy of a 2D integer array.
     */
    private int[][] deepCopy(int[][] original) {
        int[][] copy = new int[GRID_SIZE][GRID_SIZE];
        for (int i = 0; i < GRID_SIZE; i++) {
            System.arraycopy(original[i], 0, copy[i], 0, GRID_SIZE);
        }
        return copy;
    }

    /**
     * Fills the empty cells of a grid randomly, ensuring no duplicates within each 3x3 box.
     */
    private int[][] randomFill(int[][] grid, boolean[][] fixed) {
        int[][] newGrid = deepCopy(grid);
        for (int br = 0; br < GRID_SIZE; br += 3) {
            for (int bc = 0; bc < GRID_SIZE; bc += 3) {
                Set<Integer> nums = new HashSet<>();
                for (int i = 1; i <= 9; i++) nums.add(i);

                List<Cell> emptyCells = new ArrayList<>();
                for (int i = 0; i < 3; i++) {
                    for (int j = 0; j < 3; j++) {
                        int r = br + i;
                        int c = bc + j;
                        if (fixed[r][c]) {
                            nums.remove(grid[r][c]);
                        } else {
                            emptyCells.add(new Cell(r, c));
                        }
                    }
                }
                List<Integer> valuesToFill = new ArrayList<>(nums);
                Collections.shuffle(valuesToFill, random);
                for (int i = 0; i < emptyCells.size(); i++) {
                    Cell cell = emptyCells.get(i);
                    newGrid[cell.row()][cell.col()] = valuesToFill.get(i);
                }
            }
        }
        return newGrid;
    }

    /**
     * Mutates a grid by swapping two random, non-fixed cells within a random 3x3 box.
     */
    private void mutate(int[][] grid, boolean[][] fixed) {
        int br = random.nextInt(3) * 3;
        int bc = random.nextInt(3) * 3;
        List<Cell> swappableCells = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (!fixed[br + i][bc + j]) {
                    swappableCells.add(new Cell(br + i, bc + j));
                }
            }
        }

        if (swappableCells.size() >= 2) {
            Collections.shuffle(swappableCells, random);
            Cell cell1 = swappableCells.get(0);
            Cell cell2 = swappableCells.get(1);
            int temp = grid[cell1.row()][cell1.col()];
            grid[cell1.row()][cell1.col()] = grid[cell2.row()][cell2.col()];
            grid[cell2.row()][cell2.col()] = temp;
        }
    }

    /**
     * Performs a local search to improve a grid's fitness by repeatedly mutating it.
     */
    private int[][] localSearch(int[][] grid, boolean[][] fixed, int iterations) {
        int[][] bestGrid = deepCopy(grid);
        int bestScore = calculateFitness(bestGrid);
        for (int i = 0; i < iterations; i++) {
            int[][] newGrid = deepCopy(bestGrid);
            mutate(newGrid, fixed);
            int newScore = calculateFitness(newGrid);
            if (newScore < bestScore) {
                bestGrid = newGrid;
                bestScore = newScore;
            }
        }
        return bestGrid;
    }

    /**
     * The main genetic algorithm driver.
     */
    public int[][] runGeneticAlgorithm(int[][] initialGrid) {
        boolean[][] fixed = new boolean[GRID_SIZE][GRID_SIZE];
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                fixed[i][j] = initialGrid[i][j] != 0;
            }
        }

        int popSize = 100;
        int generations = 500;
        List<int[][]> population = new ArrayList<>();
        for (int i = 0; i < popSize; i++) {
            population.add(randomFill(initialGrid, fixed));
        }

        for (int g = 0; g < generations; g++) {
            population.sort(Comparator.comparingInt(this::calculateFitness));
            
            int currentFitness = calculateFitness(population.get(0));
            // Print progress to the console
            System.out.printf("Generation: %d, Best Fitness: %d\n", g, currentFitness);
            
            if (currentFitness == 0) {
                return population.get(0);
            }

            List<int[][]> nextGeneration = new ArrayList<>();
            // Elitism: Keep the top 10%
            int eliteCount = popSize / 10;
            nextGeneration.addAll(population.subList(0, eliteCount));

            while (nextGeneration.size() < popSize) {
                int[][] parent = deepCopy(population.get(random.nextInt(popSize / 2))); // Select from top 50%
                mutate(parent, fixed);
                int[][] child = localSearch(parent, fixed, 20); // Improve with local search
                nextGeneration.add(child);
            }
            population = nextGeneration;
        }
        
        population.sort(Comparator.comparingInt(this::calculateFitness));
        return population.get(0); // Return the best solution found
    }

    public static void main(String[] args) {
        // Example puzzle. 0 represents an empty cell.
        int[][] puzzle = {
            {5, 3, 0, 0, 7, 0, 0, 0, 0},
            {6, 0, 0, 1, 9, 5, 0, 0, 0},
            {0, 9, 8, 0, 0, 0, 0, 6, 0},
            {8, 0, 0, 0, 6, 0, 0, 0, 3},
            {4, 0, 0, 8, 0, 3, 0, 0, 1},
            {7, 0, 0, 0, 2, 0, 0, 0, 6},
            {0, 6, 0, 0, 0, 0, 2, 8, 0},
            {0, 0, 0, 4, 1, 9, 0, 0, 5},
            {0, 0, 0, 0, 8, 0, 0, 7, 9}
        };

        SudokuSolver solver = new SudokuSolver();
        
        System.out.println("Initial Puzzle:");
        solver.printGrid(puzzle);
        System.out.println("\nStarting solver...\n");

        int[][] solution = solver.runGeneticAlgorithm(puzzle);
        
        System.out.println("\n---------------------\n");
        System.out.println("Solved Puzzle:");
        solver.printGrid(solution);
        System.out.println("\nFinal Fitness: " + solver.calculateFitness(solution));
    }
}

