package com.example.snake;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

public class MainActivity extends Activity {
    private SnakeView game;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        game = new SnakeView(this);
        setContentView(game);
    }

    @Override
    protected void onResume() {
        super.onResume();
        game.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        game.pause();
    }

    static class SnakeView extends View {
        private static final int COLS = 20;

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random random = new Random();
        private final LinkedList<Point> snake = new LinkedList<>();
        private final LinkedList<Point> turns = new LinkedList<>();
        private final SharedPreferences prefs;

        private Point direction, food;
        private int rows, cell, left, top, score, best;
        private boolean over, running;
        private float startX, startY;

        private final Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (!running) return;
                step();
                invalidate();
                // Gets faster as the score grows
                postDelayed(this, Math.max(70, 180 - score * 4));
            }
        };

        SnakeView(Context context) {
            super(context);
            prefs = context.getSharedPreferences("snake", Context.MODE_PRIVATE);
            best = prefs.getInt("best", 0);
        }

        void resume() {
            running = true;
            removeCallbacks(tick);
            postDelayed(tick, 500);
        }

        void pause() {
            running = false;
            removeCallbacks(tick);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            cell = w / (COLS + 1);
            top = h / 10;
            rows = Math.max(10, (h - top - cell * 2) / cell);
            left = (w - cell * COLS) / 2;
            reset();
        }

        private void reset() {
            snake.clear();
            turns.clear();
            for (int i = 0; i < 4; i++) snake.add(new Point(COLS / 2 - i, rows / 2));
            direction = new Point(1, 0);
            score = 0;
            over = false;
            placeFood();
        }

        private void placeFood() {
            List<Point> free = new ArrayList<>();
            for (int x = 0; x < COLS; x++) {
                for (int y = 0; y < rows; y++) {
                    Point p = new Point(x, y);
                    if (!snake.contains(p)) free.add(p);
                }
            }
            food = free.isEmpty() ? null : free.get(random.nextInt(free.size()));
        }

        private void step() {
            if (over || rows == 0) return;
            if (!turns.isEmpty()) direction = turns.removeFirst();

            Point head = new Point(snake.getFirst().x + direction.x,
                                   snake.getFirst().y + direction.y);
            boolean eating = head.equals(food);
            // The tail moves away this turn unless the snake is eating
            Point tail = eating ? null : snake.removeLast();

            if (head.x < 0 || head.y < 0 || head.x >= COLS || head.y >= rows
                    || snake.contains(head)) {
                if (tail != null) snake.addLast(tail);
                over = true;
                return;
            }

            snake.addFirst(head);
            if (eating) {
                score++;
                if (score > best) {
                    best = score;
                    prefs.edit().putInt("best", best).apply();
                }
                placeFood();
                if (food == null) over = true;
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                startX = e.getX();
                startY = e.getY();
                if (over) {
                    reset();
                    invalidate();
                }
            } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                float dx = e.getX() - startX;
                float dy = e.getY() - startY;
                if (Math.max(Math.abs(dx), Math.abs(dy)) < cell) return true;

                Point next = Math.abs(dx) > Math.abs(dy)
                        ? new Point(dx > 0 ? 1 : -1, 0)
                        : new Point(0, dy > 0 ? 1 : -1);
                Point last = turns.isEmpty() ? direction : turns.getLast();
                // Only 90 degree turns, and remember at most two
                if (turns.size() < 2 && last.x * next.x + last.y * next.y == 0) {
                    turns.add(next);
                }
                startX = e.getX();
                startY = e.getY();
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawColor(Color.rgb(15, 23, 32));

            paint.setColor(Color.rgb(26, 38, 52));
            c.drawRect(left, top, left + COLS * cell, top + rows * cell, paint);

            paint.setColor(Color.WHITE);
            paint.setTextSize(cell * 1.2f);
            paint.setTextAlign(Paint.Align.LEFT);
            c.drawText("Score: " + score, left, top - cell, paint);
            paint.setTextAlign(Paint.Align.RIGHT);
            c.drawText("Best: " + best, left + COLS * cell, top - cell, paint);

            if (food != null) {
                paint.setColor(Color.rgb(239, 68, 68));
                c.drawCircle(left + food.x * cell + cell / 2f,
                             top + food.y * cell + cell / 2f, cell * 0.4f, paint);
            }

            for (int i = 0; i < snake.size(); i++) {
                Point p = snake.get(i);
                paint.setColor(i == 0 ? Color.rgb(134, 239, 172) : Color.rgb(34, 197, 94));
                c.drawRoundRect(left + p.x * cell + 2, top + p.y * cell + 2,
                                left + (p.x + 1) * cell - 2, top + (p.y + 1) * cell - 2,
                                cell / 4f, cell / 4f, paint);
            }

            if (over) {
                paint.setColor(Color.WHITE);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(cell * 2f);
                c.drawText("Game Over", getWidth() / 2f, getHeight() / 2f, paint);
                paint.setTextSize(cell);
                c.drawText("Tap to play again", getWidth() / 2f, getHeight() / 2f + cell * 2, paint);
            }
        }
    }
}
