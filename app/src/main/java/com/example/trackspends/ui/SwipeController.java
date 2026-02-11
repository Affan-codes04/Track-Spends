package com.example.trackspends.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackspends.R;

public class SwipeController extends ItemTouchHelper.Callback {

    public interface SwipeActionCallback {
        void onEdit(int position);
        void onDelete(int position);
    }

    private enum ButtonsState { GONE, LEFT_VISIBLE, RIGHT_VISIBLE }

    private ButtonsState buttonState = ButtonsState.GONE;

    // Use these for button touch detection, covering the full revealed area
    private RectF leftButton;
    private RectF rightButton;
    // Use these for icon hitbox detection (frozen state)
    private RectF editButton = null;
    private RectF deleteButton = null;


    private boolean swipeBack = false;
    private final float buttonWidth = 200f; // Define button width here

    private final SwipeActionCallback callback;
    private final Context context;
    // track which adapter position is currently frozen (button visible)
    private int swipedPos = RecyclerView.NO_POSITION;
    private ItemTouchHelper helper;

    public void attachHelper(ItemTouchHelper h) {
        this.helper = h;
    }



    public SwipeController(Context context, SwipeActionCallback callback) {
        this.context = context;
        this.callback = callback;
    }

    @Override
    public int getMovementFlags(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
        // Prevent swiping on header items
        if (vh.getItemViewType() == 0) { // TYPE_HEADER is 0 in TransactionAdapter
            return makeMovementFlags(0, 0);
        }
        return makeMovementFlags(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT);
    }

    @Override public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder v1,
                                    @NonNull RecyclerView.ViewHolder v2) { return false; }

    @Override public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int dir) { }
//@Override
//public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv,
//                        @NonNull RecyclerView.ViewHolder vh, float dX,
//                        float dY, int actionState, boolean isActive) {
//
//    if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
//
//        // 1. FREEZE STATE HANDLING: If a button is visible, restrict dX AND REDRAW BUTTONS
//        if (buttonState != ButtonsState.GONE) {
//
//            // Redraw the appropriate button at the full width (buttonWidth or -buttonWidth)
//            if (buttonState == ButtonsState.LEFT_VISIBLE) {
//                dX = buttonWidth;
//                drawEditButtonFrozen(c, vh.itemView, buttonWidth); // Use frozen drawing
//                rightButton = null;
//            }
//            if (buttonState == ButtonsState.RIGHT_VISIBLE) {
//                dX = -buttonWidth;
//                drawDeleteButtonFrozen(c, vh.itemView, -buttonWidth); // Use frozen drawing
//                leftButton = null;
//            }
//
//            super.onChildDraw(c, rv, vh, dX, dY, actionState, isActive);
//            // DO NOT return here, let the execution continue to the freeze decision.
//            // Returning here caused the swipeBack to be improperly handled on tap to reset.
//        }
//
//        // 2. NORMAL SWIPING: Draw buttons only when swiping AND no button is frozen
//        else {
//            if (dX > 0) { // Swiping Right (Edit)
//                drawEditButtonDynamic(c, vh.itemView, dX, buttonWidth); // Use dynamic drawing
//                rightButton = null;
//            } else if (dX < 0) { // Swiping Left (Delete)
//                drawDeleteButtonDynamic(c, vh.itemView, dX, buttonWidth); // Use dynamic drawing
//                leftButton = null;
//            }
//
//            // Limit dX during swiping
//            float limitedDX = Math.max(-buttonWidth, Math.min(dX, buttonWidth));
//            super.onChildDraw(c, rv, vh, limitedDX, dY, actionState, isActive);
//        }
//    }
//
//    // 3. FREEZE DECISION: When user releases finger
//    if (!isActive && actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
//        if (dX > buttonWidth / 2) {
//            buttonState = ButtonsState.LEFT_VISIBLE;
//            swipeBack = true;
//        } else if (dX < -buttonWidth / 2) {
//            buttonState = ButtonsState.RIGHT_VISIBLE;
//            swipeBack = true;
//        } else if (dX != 0) {
//            buttonState = ButtonsState.GONE;
//            swipeBack = true;
//        }
//    }
//
//    // Ensure that if it's GONE, it snaps back fully
//    if (buttonState == ButtonsState.GONE) {
//        super.onChildDraw(c, rv, vh, dX, dY, actionState, isActive);
//    }
//}
    // ... inside SwipeController.java ...

    @Override
    public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv,
                            @NonNull RecyclerView.ViewHolder vh, float dX,
                            float dY, int actionState, boolean isActive) {

        // Prevent swiping/touching on header items
        if (vh.getItemViewType() == 0) {
            super.onChildDraw(c, rv, vh, dX, dY, actionState, isActive);
            return;
        }

        if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {

            // 1. FREEZE STATE HANDLING: If a button is visible, restrict dX AND REDRAW BUTTONS
            if (buttonState != ButtonsState.GONE) {

                // Set dX to the frozen value
                if (buttonState == ButtonsState.LEFT_VISIBLE) {
                    dX = buttonWidth;
                    drawEditButtonFrozen(c, vh.itemView, buttonWidth);
                    rightButton = null;
                }
                if (buttonState == ButtonsState.RIGHT_VISIBLE) {
                    dX = -buttonWidth;
                    drawDeleteButtonFrozen(c, vh.itemView, -buttonWidth);
                    leftButton = null;
                }

                super.onChildDraw(c, rv, vh, dX, dY, actionState, isActive);

                // Exit early here if frozen and active, to prevent button flickering during active touch
                // when the button state is set.
                // If frozen, we rely on the drawFrozen methods to set the final touch area.

            }

            // 2. NORMAL SWIPING: Draw buttons only when swiping AND no button is frozen
            else {
                if (dX > 0) { // Swiping Right (Edit)
                    drawEditButtonDynamic(c, vh.itemView, dX, buttonWidth);
                    rightButton = null;
                } else if (dX < 0) { // Swiping Left (Delete)
                    drawDeleteButtonDynamic(c, vh.itemView, dX, buttonWidth);
                    leftButton = null;
                }

                // Limit dX during swiping
                float limitedDX = Math.max(-buttonWidth, Math.min(dX, buttonWidth));
                super.onChildDraw(c, rv, vh, limitedDX, dY, actionState, isActive);
            }
        }

        // 3. FREEZE DECISION: When user releases finger
        if (!isActive && actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
            if (dX > buttonWidth / 2) {
                buttonState = ButtonsState.LEFT_VISIBLE;
                swipeBack = true;
                swipedPos = vh.getAdapterPosition();
            } else if (dX < -buttonWidth / 2) {
                buttonState = ButtonsState.RIGHT_VISIBLE;
                swipeBack = true;
                swipedPos = vh.getAdapterPosition();
            } else if (dX != 0) {
                buttonState = ButtonsState.GONE;
                swipeBack = true;
                swipedPos = RecyclerView.NO_POSITION;
            }
        }


        // Ensure that if it's GONE, it snaps back fully
        if (buttonState == ButtonsState.GONE) {
            super.onChildDraw(c, rv, vh, dX, dY, actionState, isActive);
        }
    }

// --- DYNAMIC DRAWING (Used while user is actively swiping) ---

    private void drawDeleteButtonDynamic(Canvas c, View itemView, float dX, float buttonWidth) {

        // TOUCH AREA (This will stretch from item edge towards center as dX increases)
        rightButton = new RectF(
                itemView.getRight() + dX, // dynamically move with swipe
                itemView.getTop(),
                itemView.getRight(),
                itemView.getBottom()
        );

        Paint p = new Paint();
        p.setColor(Color.parseColor("#E53935")); // Red background
        c.drawRect(rightButton, p);

        Drawable icon = ContextCompat.getDrawable(context, R.drawable.ic_delete);
        if (icon != null) {
            icon.setTint(Color.WHITE);
            int iconSize = 65;

            // Center icon within the dynamically drawn rightButton area
            int left = (int) (rightButton.centerX() - iconSize / 2);
            int top = (int) (rightButton.centerY() - iconSize / 2);

            icon.setBounds(left, top, left + iconSize, top + iconSize);
            icon.draw(c);
        }
    }


    private void drawEditButtonDynamic(Canvas c, View itemView, float dX, float buttonWidth) {

        // TOUCH AREA (This will stretch from item edge towards center as dX increases)
        leftButton = new RectF(
                itemView.getLeft(),
                itemView.getTop(),
                itemView.getLeft() + dX, // dynamically move with swipe
                itemView.getBottom()
        );

        Paint p = new Paint();
        p.setColor(Color.parseColor("#2196F3")); // Blue background
        c.drawRect(leftButton, p);

        Drawable icon = ContextCompat.getDrawable(context, R.drawable.ic_edit);
        if (icon != null) {
            icon.setTint(Color.WHITE);
            int iconSize = 65;

            // Center icon within the dynamically drawn leftButton area
            int left = (int) (leftButton.centerX() - iconSize / 2);
            int top = (int) (leftButton.centerY() - iconSize / 2);

            icon.setBounds(left, top, left + iconSize, top + iconSize);
            icon.draw(c);
        }
    }

// --- FROZEN DRAWING (Used when the card is stopped and the button is visible) ---

    private void drawDeleteButtonFrozen(Canvas c, View itemView, float frozenDx) {

        // TOUCH AREA (Fixed at full button width)
        rightButton = new RectF(
                itemView.getRight() + frozenDx, // This is itemView.getRight() - buttonWidth
                itemView.getTop(),
                itemView.getRight(),
                itemView.getBottom()
        );

        Paint p = new Paint();
        p.setColor(Color.parseColor("#E53935")); // Red background
        c.drawRect(rightButton, p);


        Drawable icon = ContextCompat.getDrawable(context, R.drawable.ic_delete);
        if (icon != null) {
            icon.setTint(Color.WHITE);
            int iconSize = 65;

            // Center icon within the fixed rightButton area
            int left = (int) (rightButton.centerX() - iconSize / 2);
            int top = (int) (rightButton.centerY() - iconSize / 2);

            icon.setBounds(left, top, left + iconSize, top + iconSize);
            icon.draw(c);
        }
        deleteButton = new RectF(
                rightButton.centerX() - 32,
                rightButton.centerY() - 32,
                rightButton.centerX() + 32,
                rightButton.centerY() + 32
        );

    }


    private void drawEditButtonFrozen(Canvas c, View itemView, float frozenDx) {

        // TOUCH AREA (Fixed at full button width)
        leftButton = new RectF(
                itemView.getLeft(),
                itemView.getTop(),
                itemView.getLeft() + frozenDx, // This is itemView.getLeft() + buttonWidth
                itemView.getBottom()
        );

        Paint p = new Paint();
        p.setColor(Color.parseColor("#2196F3")); // Blue background
        c.drawRect(leftButton, p);

        Drawable icon = ContextCompat.getDrawable(context, R.drawable.ic_edit);
        if (icon != null) {
            icon.setTint(Color.WHITE);
            int iconSize = 65;

            // Center icon within the fixed leftButton area
            int left = (int) (leftButton.centerX() - iconSize / 2);
            int top = (int) (leftButton.centerY() - iconSize / 2);

            icon.setBounds(left, top, left + iconSize, top + iconSize);
            icon.draw(c);
        }
        editButton = new RectF(
                leftButton.centerX() - 32,
                leftButton.centerY() - 32,
                leftButton.centerX() + 32,
                leftButton.centerY() + 32
        );

    }

    @Override
    public float getSwipeThreshold(@NonNull RecyclerView.ViewHolder viewHolder) {
        return 0.5f; // Standard threshold is fine
    }

    @Override
    public int convertToAbsoluteDirection(int flags, int layoutDirection) {
        if (swipeBack) {
            swipeBack = false;
            if (buttonState == ButtonsState.GONE) {
                return 0; // Snap back to center
            }
        }
        return super.convertToAbsoluteDirection(flags, layoutDirection);
    }

    // Touch handler for clicks/taps on the buttons or tap outside to reset
//    public boolean onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
//
//        if (buttonState == ButtonsState.GONE) return false;
//
//        View child = rv.findChildViewUnder(e.getX(), e.getY());
//
//        if (e.getAction() == MotionEvent.ACTION_UP) {
//            float x = e.getX();
//            float y = e.getY();
//
//            if (child == null) {
//                reset(rv, -1);
//                return true;
//            }
//
//            int pos = rv.getChildAdapterPosition(child);
//            boolean handled = false;
//
//            // Check if the tap landed on the revealed button area
//            if (buttonState == ButtonsState.LEFT_VISIBLE && leftButton != null && leftButton.contains(x, y)) {
//                // Reset view first for clean UI, then call action
//                reset(rv, pos);
//                callback.onEdit(pos);
//                handled = true;
//            }
//
//            if (buttonState == ButtonsState.RIGHT_VISIBLE && rightButton != null && rightButton.contains(x, y)) {
//                // Reset view first for clean UI, then call action
//                reset(rv, pos);
//                callback.onDelete(pos);
//                handled = true;
//            }
//
//            if (!handled) {
//                // If the item was tapped, but not on a button (e.g., tapped the exposed part of the card)
//                reset(rv, pos);
//                handled = true;
//            }
//
//            return handled;
//        }
//
//        return false;
//    }
    // ... inside SwipeController.java ...
// Touch handler for clicks/taps on the buttons or tap outside to reset

    public boolean onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
        // nothing visible → nothing to handle
        if (buttonState == ButtonsState.GONE || swipedPos == RecyclerView.NO_POSITION) return false;

        // only handle ACTION_UP (you can add DOWN intercept if needed)
        if (e.getAction() != MotionEvent.ACTION_UP) return false;

        float x = e.getX();
        float y = e.getY();

        // use the stored swipedPos (adapter position) rather than findChildViewUnder
        int pos = swipedPos;
        if (pos == RecyclerView.NO_POSITION) {
            reset(rv, -1);
            return true;
        }

        boolean handled = false;

        // If you want strict icon area taps, test editButton/deleteButton (smaller) first.
        if (buttonState == ButtonsState.LEFT_VISIBLE) {
            if (editButton != null && editButton.contains(x, y)) {
                // trigger edit immediately
                callback.onEdit(pos);
                handled = true;
            } else if (leftButton != null && leftButton.contains(x, y)) {
                // tapped the exposed area but not icon — treat as tap to open edit too
                callback.onEdit(pos);
                handled = true;
            }
        }

        if (buttonState == ButtonsState.RIGHT_VISIBLE) {
            if (deleteButton != null && deleteButton.contains(x, y)) {
                callback.onDelete(pos);
                handled = true;
            } else if (rightButton != null && rightButton.contains(x, y)) {
                // tapped the exposed area — open delete dialog as well
                callback.onDelete(pos);
                handled = true;
            }
        }

        if (!handled) {
            // tapped outside the buttons on the exposed card → just reset
            reset(rv, pos);
            return true;
        }

        // Delay reset a tiny bit so dialog creation isn't interrupted by view recycling/notify
        rv.postDelayed(() -> reset(rv, pos), 120); // 120ms is a good small delay
        return true;
    }


    // This method is called to collapse the view (reset state)
//    private void reset(RecyclerView rv, int pos) {
//        buttonState = ButtonsState.GONE;
//        leftButton = null;
//        rightButton = null;
//        editButton = null;
//        deleteButton = null;
//        swipedPos = RecyclerView.NO_POSITION;
//        swipeBack = true; // Ensure the view snaps back
//
//        if (pos >= 0) {
//            rv.getAdapter().notifyItemChanged(pos);
//        } else {
//            // For a general reset (tap outside), we force a refresh on the whole list (less ideal but simple)
//            rv.getAdapter().notifyDataSetChanged();
//        }
//        rv.post(() -> {
//            rv.invalidateItemDecorations();
//            rv.requestLayout();
//        });
//
//    }
    private void reset(RecyclerView rv, int pos) {
        buttonState = ButtonsState.GONE;
        leftButton = null;
        rightButton = null;
        editButton = null;
        deleteButton = null;
        swipedPos = RecyclerView.NO_POSITION;
        swipeBack = false;

        // Force-terminate the swipe inside ItemTouchHelper
        if (helper != null) {
            helper.attachToRecyclerView(null);      // 🔥 detach → wipes swipe state fully
            helper.attachToRecyclerView(rv);        // 🔥 reattach → fresh state
        }

        if (pos >= 0) rv.getAdapter().notifyItemChanged(pos);
        else rv.getAdapter().notifyDataSetChanged();

        rv.post(() -> {
            RecyclerView.ViewHolder vh = rv.findViewHolderForAdapterPosition(pos);
            if (vh != null) vh.itemView.setTranslationX(0f);
        });
    }

}