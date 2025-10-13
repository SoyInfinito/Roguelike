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
    private int lastTriedWallX = -1;
    private int lastTriedWallY = -1;
    private String lastMessage = "";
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
        // Compute FOV around player and render visible/explored tiles
        currentLevel.computeFOV(playerX, playerY, Constants.FOV_RADIUS);
        for (int y = 0; y < Constants.HEIGHT; y++) {
            for (int x = 0; x < Constants.WIDTH; x++) {
                if (x == playerX && y == playerY) {
                    System.out.print('@');
                } else if (currentLevel.visible[x][y]) {
                    char tile = currentLevel.map[x][y];
                    // If this is a wall but adjacent to the player, show as '+' to indicate nearby wall
                    if (tile == '#') {
                        if (Math.abs(x - playerX) + Math.abs(y - playerY) == 1) System.out.print('+');
                        else System.out.print('#');
                    } else {
                        System.out.print(tile);
                    }
                } else if (currentLevel.explored[x][y]) {
                    // Show explored floors dimly
                    char c = currentLevel.map[x][y];
                    if (x == lastTriedWallX && y == lastTriedWallY) {
                        // attempted wall (if it's explored show 'X')
                        System.out.print('X');
                    } else if (c == '.') System.out.print(',');
                    else System.out.print('#');
                } else {
                    System.out.print(' ');
                }
            }
            System.out.println();
        }
        // HUD message line
        if (lastMessage != null && !lastMessage.isEmpty()) {
            System.out.println(lastMessage);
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

        int attemptX = newX;
        int attemptY = newY;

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
            // Treat the outer boundary as wall as well: clamp attemptX/Y to map bounds for display
            int clampedX = Math.max(0, Math.min(attemptX, Constants.WIDTH - 1));
            int clampedY = Math.max(0, Math.min(attemptY, Constants.HEIGHT - 1));
            if (clampedX >= 0 && clampedX < Constants.WIDTH && clampedY >= 0 && clampedY < Constants.HEIGHT && currentLevel.map[clampedX][clampedY] == '#') {
                lastTriedWallX = clampedX;
                lastTriedWallY = clampedY;
                currentLevel.explored[clampedX][clampedY] = true;
            }
            // HUD message
            lastMessage = "You hit a wall";
            newX = playerX;
            newY = playerY;
        }

        // Place player at new position
    currentLevel.map[newX][newY] = '@';
        playerX = newX;
        playerY = newY;

        // Do not clear lastTriedWall here — keep 'X' persistent until user clears it or the tile changes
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
    boolean[][] visible;
    boolean[][] explored;
    private Random random = new Random();

    public Level(int width, int height) {
        map = new char[width][height];
        visible = new boolean[width][height];
        explored = new boolean[width][height];
        // Fill with walls initially
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                map[x][y] = '#';
                visible[x][y] = false;
                explored[x][y] = false;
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

    // Compute FOV using recursive shadowcasting (octant-based)
    public void computeFOV(int cx, int cy, int radius) {
        int w = map.length;
        int h = map[0].length;
        // Clear visibility for this frame
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) visible[x][y] = false;
        }
        visible[cx][cy] = true;
        explored[cx][cy] = true;

        // Octant multipliers (xx, xy, yx, yy)
        final int[][] mult = new int[][] {
            {1, 0, 0, 1}, {0, 1, 1, 0}, {-1, 0, 0, 1}, {0, -1, 1, 0},
            {1, 0, 0, -1}, {0, 1, -1, 0}, {-1, 0, 0, -1}, {0, -1, -1, 0}
        };

        for (int oct = 0; oct < 8; oct++) {
            castLight(cx, cy, 1, 1.0, 0.0, radius, mult[oct][0], mult[oct][1], mult[oct][2], mult[oct][3]);
        }
    }

    // Recursive shadowcasting helper for one octant
    private void castLight(int cx, int cy, int row, double start, double end, int radius, int xx, int xy, int yx, int yy) {
        if (start < end) return;
        double newStart = 0.0;
        for (int depth = row; depth <= radius; depth++) {
            boolean blocked = false;
            for (int i = -depth; i <= 0; i++) {
                double lSlope = (i - 0.5) / (depth + 0.5);
                double rSlope = (i + 0.5) / (depth - 0.5);
                if (start < rSlope) continue;
                if (end > lSlope) break;

                int dx = i;
                int dy = depth;
                int ax = cx + dx * xx + dy * xy;
                int ay = cy + dx * yx + dy * yy;
                if (ax < 0 || ay < 0 || ax >= map.length || ay >= map[0].length) continue;

                double dist2 = dx * dx + dy * dy;
                if (dist2 <= radius * radius) {
                    visible[ax][ay] = true;
                    explored[ax][ay] = true;
                }

                if (blocked) {
                    if (map[ax][ay] == '#') {
                        newStart = rSlope;
                        continue;
                    } else {
                        blocked = false;
                        start = newStart;
                    }
                } else {
                    if (map[ax][ay] == '#') {
                        blocked = true;
                        newStart = rSlope;
                        castLight(cx, cy, depth + 1, start, lSlope, radius, xx, xy, yx, yy);
                    }
                }
            }
            if (blocked) break;
        }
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