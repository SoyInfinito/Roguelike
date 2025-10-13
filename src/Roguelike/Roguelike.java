package Roguelike;

import java.util.Scanner;

public class Roguelike {
    private static final int WIDTH = 10;
    private static final int HEIGHT = 10;
    private char[][] map;
    private int playerX;
    private int playerY;

    public Roguelike() {
        // Initialize the map with walls (#) on borders and floor (.) inside
        map = new char[WIDTH][HEIGHT];
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (x == 0 || x == WIDTH - 1 || y == 0 || y == HEIGHT - 1) {
                    map[x][y] = '#';  // Wall
                } else {
                    map[x][y] = '.';  // Floor
                }
            }
        }
        // Start player in the center
        playerX = WIDTH / 2;
        playerY = HEIGHT / 2;
        map[playerX][playerY] = '@';  // Player symbol
    }

    // Display the map
    private void display() {
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                System.out.print(map[x][y]);
            }
            System.out.println();
        }
    }

    // Handle player movement
    private void movePlayer(char direction) {
        // Remove player from current position
        map[playerX][playerY] = '.';

        // Calculate new position
        int newX = playerX;
        int newY = playerY;
        switch (direction) {
            case 'w': newY--; break;  // Up
            case 's': newY++; break;  // Down
            case 'a': newX--; break;  // Left
            case 'd': newX++; break;  // Right
            default: System.out.println("Invalid input. Use W/A/S/D.");
        }

        // Check if new position is valid (within bounds and not a wall)
        if (newX >= 0 && newX < WIDTH && newY >= 0 && newY < HEIGHT && map[newX][newY] != '#') {
            playerX = newX;
            playerY = newY;
        }

        // Place player at new (or old) position
        map[playerX][playerY] = '@';
    }

    public static void main(String[] args) {
        Roguelike game = new Roguelike();
        Scanner scanner = new Scanner(System.in);

        System.out.println("Roguelike Starter - Use W/A/S/D to move, Q to quit.");

        while (true) {
            game.display();
            System.out.print("Enter move: ");
            String input = scanner.nextLine().toLowerCase();
            if (input.equals("q")) {
                System.out.println("Goodbye!");
                break;
            } else if (input.length() == 1) {
                game.movePlayer(input.charAt(0));
            } else {
                System.out.println("Invalid input. Use a single key: W/A/S/D or Q.");
            }
        }
        scanner.close();
    }
}