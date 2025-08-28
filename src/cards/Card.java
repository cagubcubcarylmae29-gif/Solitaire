package cards;

/**
 * Represents a playing card with suit, rank, and face-up/face-down state
 */
public class Card {
    private Suit suit;
    private Rank rank;
    private boolean faceUp;
    
    /**
     * Constructor - creates a face-down card by default
     */
    public Card(Suit suit, Rank rank) {
        this.suit = suit;
        this.rank = rank;
        this.faceUp = false; // Cards start face-down by default
    }
    
    /**
     * Constructor with face-up state
     */
    public Card(Suit suit, Rank rank, boolean faceUp) {
        this.suit = suit;
        this.rank = rank;
        this.faceUp = faceUp;
    }
    
    // Getters
    public Suit getSuit() {
        return suit;
    }
    
    public Rank getRank() {
        return rank;
    }
    
    /**
     * Returns the numerical value of the card (Ace=1, Jack=11, Queen=12, King=13)
     */
    public int getValue() {
        return rank.getValue();
    }
    
    /**
     * Returns the color of the card (RED for Hearts/Diamonds, BLACK for Clubs/Spades)
     */
    public Color getColor() {
        return suit.getColor();
    }
    
    /**
     * Checks if the card is face-up
     * @return true if the card is face-up, false if face-down
     */
    public boolean isFaceUp() {
        return faceUp;
    }
    
    /**
     * Checks if the card is face-down
     * @return true if the card is face-down, false if face-up
     */
    public boolean isFaceDown() {
        return !faceUp;
    }
    
    // Setters
    /**
     * Sets the face-up state of the card
     * @param faceUp true to make the card face-up, false for face-down
     */
    public void setFaceUp(boolean faceUp) {
        this.faceUp = faceUp;
    }
    
    /**
     * Flips the card to face-up
     */
    public void flipUp() {
        this.faceUp = true;
    }
    
    /**
     * Flips the card to face-down
     */
    public void flipDown() {
        this.faceUp = false;
    }
    
    /**
     * Toggles the face-up state of the card
     */
    public void flip() {
        this.faceUp = !this.faceUp;
    }
    
    @Override
    public String toString() {
        if (faceUp) {
            return rank.toString() + suit.toString();
        } else {
            return "[??]"; // Representation for face-down cards
        }
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        
        Card card = (Card) obj;
        return suit == card.suit && rank == card.rank;
    }
    
    @Override
    public int hashCode() {
        return suit.hashCode() * 31 + rank.hashCode();
    }
}