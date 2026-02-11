package me.timwastaken.mobarmy.phases;

import me.timwastaken.mobarmy.game.GameManager;

public abstract class GamePhase {
    protected final GameManager gameManager;

    public GamePhase(GameManager gameManager) {
        this.gameManager = gameManager;
    }

    public abstract void start();
    public abstract void end();
}
