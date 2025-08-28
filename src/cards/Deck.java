package cards;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class Deck {
    private static final Map<Character, Suit> SUIT_MAP = new HashMap<>();
    private static final Map<String, Rank> RANK_MAP = new HashMap<>();
    
    static {
        SUIT_MAP.put('D', Suit.DIAMONDS);
        SUIT_MAP.put('H', Suit.HEARTS);
        SUIT_MAP.put('C', Suit.CLUBS);
        SUIT_MAP.put('S', Suit.SPADES);
        
        RANK_MAP.put("A", Rank.ACE);
        RANK_MAP.put("2", Rank.TWO);
        RANK_MAP.put("3", Rank.THREE);
        RANK_MAP.put("4", Rank.FOUR);
        RANK_MAP.put("5", Rank.FIVE);
        RANK_MAP.put("6", Rank.SIX);
        RANK_MAP.put("7", Rank.SEVEN);
        RANK_MAP.put("8", Rank.EIGHT);
        RANK_MAP.put("9", Rank.NINE);
        RANK_MAP.put("10", Rank.TEN);
        RANK_MAP.put("J", Rank.JACK);
        RANK_MAP.put("Q", Rank.QUEEN);
        RANK_MAP.put("K", Rank.KING);
    }

    private List<Card> cards = new ArrayList<>();

    public Deck() {
    }

    public void loadFromFile(String filename, boolean shuffle) {
        cards.clear();
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line = br.readLine();
            if (line == null || line.trim().isEmpty()) {
                throw new IOException("Deck file is empty");
            }
            String[] tokens = line.split(",");
            for (String token : tokens) {
                token = token.trim();
                if (!token.isEmpty()) {
                    cards.add(parseCard(token));
                }
            }
            if (cards.size() != 52) {
                throw new IllegalStateException("Deck must contain exactly 52 cards, found: " + cards.size());
            }
            Set<Card> uniqueCards = new HashSet<>(cards);
            if (uniqueCards.size() != 52) {
                throw new IllegalStateException("Deck contains duplicate cards");
            }
            System.out.println("Loaded deck: " + cards.stream()
                    .map(card -> card.getSuit().getSymbol() + "-" + card.getRank().getSymbol())
                    .collect(Collectors.joining(", ")));
            if (shuffle) {
                Collections.shuffle(cards);
                System.out.println("Shuffled deck: " + cards.stream()
                        .map(card -> card.getSuit().getSymbol() + "-" + card.getRank().getSymbol())
                        .collect(Collectors.joining(", ")));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Error reading deck file: " + filename, e);
        }
    }

    private Card parseCard(String token) {
        String[] parts = token.split("-");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid card format: " + token);
        }
        char suitChar = parts[0].charAt(0);
        String rankStr = parts[1];

        Suit suit = SUIT_MAP.get(suitChar);
        if (suit == null) {
            throw new IllegalArgumentException("Unknown suit: " + suitChar);
        }
        Rank rank = RANK_MAP.get(rankStr);
        if (rank == null) {
            throw new IllegalArgumentException("Unknown rank: " + rankStr);
        }
        return new Card(suit, rank, false);
    }

    public List<Card> getCards() {
        return new ArrayList<>(cards); // Return a copy to prevent external modification
    }
}