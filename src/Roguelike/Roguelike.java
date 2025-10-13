package Roguelike;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import java.util.Scanner;

public class Roguelike {
    private Deque<Level> levelStack;  // Stack for previous levels (for going up)
    private Level currentLevel;
    private int playerX;
    private int playerY;
    private int currentFloor = 1;

    public Roguelike() {
        levelStack = new ArrayDeque<>();
        generateNewLevel();
    }

    // Generate a new level using BSP
    private void generateNewLevel() {
    currentLevel = new Level(Constants.WIDTH, Constants.HEIGHT);
    BSPNode root = new BSPNode(0, 0, Constants.WIDTH, Constants.HEIGHT);
    root.split(Constants.MAX_ITERATIONS);
        currentLevel.carveRoomsAndCorridors(root);

        // Place stairs in random rooms (ensure different rooms)
        currentLevel.placeStairs();

        // Place player on the up stair if coming from above, else random floor tile
        if (levelStack.isEmpty()) {
            currentLevel.placePlayerRandomly();
        } else {
            currentLevel.placePlayerOnUpStair();
        }
        playerX = currentLevel.playerStartX;
        playerY = currentLevel.playerStartY;
        currentLevel.map[playerX][playerY] = '@';
    }

    // Display the current map
    private void display() {
        System.out.println("Floor " + currentFloor);
        for (int y = 0; y < Constants.HEIGHT; y++) {
            for (int x = 0; x < Constants.WIDTH; x++) {
                System.out.print(currentLevel.map[x][y]);
            }
            System.out.println();
        }
    }

    // Handle player movement and stair traversal
    private void movePlayer(char direction) {
        // Remove player from current position
        currentLevel.map[playerX][playerY] = currentLevel.underlyingTile(playerX, playerY);

        // Calculate new position
        int newX = playerX;
        int newY = playerY;
        switch (direction) {
            case 'w': newY--; break;
            case 's': newY++; break;
            case 'a': newX--; break;
            case 'd': newX++; break;
            default: System.out.println("Invalid input. Use W/A/S/D.");
        }

        // Check validity
    if (newX >= 0 && newX < Constants.WIDTH && newY >= 0 && newY < Constants.HEIGHT && currentLevel.map[newX][newY] != '#') {
            char target = currentLevel.map[newX][newY];
            if (target == '>') {
                // Go down: Push current level to stack, generate new
                levelStack.push(currentLevel);
                currentFloor++;
                generateNewLevel();
                return;  // Display will show new level
            } else if (target == '<') {
                // Go up: Pop previous level if exists
                if (!levelStack.isEmpty()) {
                    currentLevel = levelStack.pop();
                    currentFloor--;
                    playerX = currentLevel.downStairX;  // Appear at the down stair of previous level
                    playerY = currentLevel.downStairY;
                } else {
                    System.out.println("You're already on the top floor!");
                    // Revert move if can't go up
                    newX = playerX;
                    newY = playerY;
                }
            } else {
                // Normal move
                playerX = newX;
                playerY = newY;
            }
        } else {
            // Invalid: revert
            newX = playerX;
            newY = playerY;
        }

        // Place player at new position
    currentLevel.map[newX][newY] = '@';
        playerX = newX;
        playerY = newY;
    }

    public static void main(String[] args) {
        Roguelike game = new Roguelike();
        Scanner scanner = new Scanner(System.in);

        System.out.println("Roguelike with BSP Dungeons - Use W/A/S/D to move, Q to quit. '>' down, '<' up.");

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

// Level class to hold map and stair positions
class Level {
    char[][] map;
    int playerStartX, playerStartY;
    int upStairX, upStairY;
    int downStairX, downStairY;
    private Random random = new Random();

    public Level(int width, int height) {
        map = new char[width][height];
        // Fill with walls initially
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                map[x][y] = '#';
            }
        }
    }

    // Carve rooms and corridors from BSP tree
    public void carveRoomsAndCorridors(BSPNode node) {
        if (node == null) return;

        if (node.isLeaf()) {
            // Carve a room in this leaf (random size within bounds)
            int maxRoomWidthChoice = node.width - Constants.MIN_ROOM_SIZE + 1;
            int roomWidth;
            if (maxRoomWidthChoice <= 0) {
                roomWidth = Math.max(1, node.width);
            } else {
                roomWidth = random.nextInt(maxRoomWidthChoice) + Constants.MIN_ROOM_SIZE;
            }

            int maxRoomHeightChoice = node.height - Constants.MIN_ROOM_SIZE + 1;
            int roomHeight;
            if (maxRoomHeightChoice <= 0) {
                roomHeight = Math.max(1, node.height);
            } else {
                roomHeight = random.nextInt(maxRoomHeightChoice) + Constants.MIN_ROOM_SIZE;
            }

            int roomXChoice = node.width - roomWidth + 1;
            int roomX = node.x + (roomXChoice <= 0 ? 0 : random.nextInt(roomXChoice));
            int roomYChoice = node.height - roomHeight + 1;
            int roomY = node.y + (roomYChoice <= 0 ? 0 : random.nextInt(roomYChoice));

            for (int rx = roomX; rx < roomX + roomWidth; rx++) {
                for (int ry = roomY; ry < roomY + roomHeight; ry++) {
                    map[rx][ry] = '.';
                }
            }
            node.roomX = roomX;
            node.roomY = roomY;
            node.roomWidth = roomWidth;
            node.roomHeight = roomHeight;
        } else {
            // Recurse on children
            carveRoomsAndCorridors(node.left);
            carveRoomsAndCorridors(node.right);

            // Connect sibling rooms with a corridor
            connectRooms(node.left, node.right);
        }
    }

    // Connect two rooms with a corridor (simple L-shaped if needed)
    private void connectRooms(BSPNode a, BSPNode b) {
        int[] ac = roomCenter(a);
        int[] bc = roomCenter(b);
        int ax = ac[0];
        int ay = ac[1];
        int bx = bc[0];
        int by = bc[1];

        // Horizontal then vertical, or vice versa (random)
        if (random.nextBoolean()) {
            for (int x = Math.min(ax, bx); x <= Math.max(ax, bx); x++) {
                map[x][ay] = '.';
            }
            for (int y = Math.min(ay, by); y <= Math.max(ay, by); y++) {
                map[bx][y] = '.';
            }
        } else {
            for (int y = Math.min(ay, by); y <= Math.max(ay, by); y++) {
                map[ax][y] = '.';
            }
            for (int x = Math.min(ax, bx); x <= Math.max(ax, bx); x++) {
                map[x][by] = '.';
            }
        }
    }

    // Find a safe center position for a node's room. If the node has no room, search children, otherwise use node center.
    private int[] roomCenter(BSPNode node) {
        if (node == null) return new int[]{0,0};
        if (node.roomWidth > 0 && node.roomHeight > 0) {
            int rx = node.roomX + (node.roomWidth <= 1 ? 0 : random.nextInt(node.roomWidth));
            int ry = node.roomY + (node.roomHeight <= 1 ? 0 : random.nextInt(node.roomHeight));
            return new int[]{rx, ry};
        }
        // Search children for a leaf with a room
        if (node.left != null) {
            int[] lc = roomCenter(node.left);
            if (!(lc[0] == 0 && lc[1] == 0) || (node.left.roomWidth > 0)) return lc;
        }
        if (node.right != null) {
            int[] rc = roomCenter(node.right);
            if (!(rc[0] == 0 && rc[1] == 0) || (node.right.roomWidth > 0)) return rc;
        }
        // Fallback: use center of node area
        int cx = node.x + Math.max(0, node.width / 2);
        int cy = node.y + Math.max(0, node.height / 2);
        // Clamp to map bounds
        cx = Math.max(0, Math.min(cx, map.length - 1));
        cy = Math.max(0, Math.min(cy, map[0].length - 1));
        return new int[]{cx, cy};
    }

    // Place stairs in random distinct rooms
    public void placeStairs() {
        // For simplicity, place randomly on floor tiles, ensuring not the same position
        do {
              upStairX = random.nextInt(Constants.WIDTH);
              upStairY = random.nextInt(Constants.HEIGHT);
        } while (map[upStairX][upStairY] != '.');
        map[upStairX][upStairY] = '<';

        do {
              downStairX = random.nextInt(Constants.WIDTH);
              downStairY = random.nextInt(Constants.HEIGHT);
        } while (map[downStairX][downStairY] != '.' || (downStairX == upStairX && downStairY == upStairY));
        map[downStairX][downStairY] = '>';
    }

    // Place player randomly on a floor tile (not on stairs)
    public void placePlayerRandomly() {
        do {
              playerStartX = random.nextInt(Constants.WIDTH);
              playerStartY = random.nextInt(Constants.HEIGHT);
        } while (map[playerStartX][playerStartY] != '.');
    }

    // Place player on up stair (for new levels)
    public void placePlayerOnUpStair() {
        playerStartX = upStairX;
        playerStartY = upStairY;
    }

    // Get the underlying tile (for removing player from stairs)
    public char underlyingTile(int x, int y) {
        if (x == upStairX && y == upStairY) return '<';
        if (x == downStairX && y == downStairY) return '>';
        return '.';
    }
}

// BSP Node class
class BSPNode {
    int x, y, width, height;
    BSPNode left, right;
    int roomX, roomY, roomWidth, roomHeight;  // For leaf nodes
    private Random random = new Random();

    public BSPNode(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    // Recursively split (horizontal or vertical)
    public void split(int iterations) {
        // Stop splitting if no iterations left or area too small to split
        if (iterations <= 0 || width <= 2 || height <= 2) {
            return;
        }

        boolean horizontal = random.nextBoolean();
        if (width > height * 1.25) horizontal = false;
        else if (height > width * 1.25) horizontal = true;

        int dim = horizontal ? height : width;
        // Compute a safe split range to avoid nextInt(0)
        int min = Math.max(1, dim / 4);
        int max = Math.max(min + 1, dim - min);
        int splitPos;
        if (max <= min) {
            splitPos = min;
        } else {
            splitPos = random.nextInt(max - min) + min; // in [min, max-1]
        }

        if (horizontal) {
            left = new BSPNode(x, y, width, splitPos);
            right = new BSPNode(x, y + splitPos, width, height - splitPos);
        } else {
            left = new BSPNode(x, y, splitPos, height);
            right = new BSPNode(x + splitPos, y, width - splitPos, height);
        }

        left.split(iterations - 1);
        right.split(iterations - 1);
    }

    public boolean isLeaf() {
        return left == null && right == null;
    }
}