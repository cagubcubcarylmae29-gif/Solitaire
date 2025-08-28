package main;

import logic.KlondikeGame;
import java.util.Scanner;

public class SolitaireMain {

	public static void main(String[] args) {
		  Scanner scanner = new Scanner(System.in);
	        System.out.println("╔═══════════════════════════════════╗");
	        System.out.println("║   KLONDIKE SOLITAIRE AUTO-PLAYER  ║");
	        System.out.println("╚═══════════════════════════════════╝");

	        System.out.print("\nShuffle the deck? (y/n, default=n): ");
	        String shuffleChoice = scanner.nextLine().trim().toLowerCase();
	        boolean shuffle = shuffleChoice.equals("y") || shuffleChoice.equals("yes");

	        System.out.print("Use draw-three mode? (y/n, default=n): ");
	        String drawChoice = scanner.nextLine().trim().toLowerCase();
	        boolean drawThree = drawChoice.equals("y") || drawChoice.equals("yes");

	        System.out.print("Enter deck file path (or press Enter for default 'input.txt'): ");
	        String deckPath = scanner.nextLine().trim();

	        KlondikeGame game;
	        try {
	            if (deckPath.isEmpty()) {
	                game = new KlondikeGame(shuffle, drawThree);
	            } else {
	                game = new KlondikeGame(deckPath, shuffle, drawThree);
	            }
	            System.out.println("\nStarting game...\n");
	            game.play();
	        } catch (IllegalStateException e) {
	            System.err.println("Failed to start game: " + e.getMessage());
	        }

	        scanner.close();
	    }
	}