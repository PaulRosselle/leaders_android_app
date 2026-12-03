package com.leaders.app.utilities;

import android.transition.ChangeBounds;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.leaders.R;
import com.leaders.app.views.board.BoardView;
import com.leaders.app.views.duel.PlayerBottomView;

import java.util.List;

public class AlignmentUtils {
    private static final int BOARD_SIDE_MARGIN_DP = 8;

    private AlignmentUtils(){
        throw new AssertionError("Cannot instantiate utility class");
    }


    public static void alignBoardView(boolean alignBottom, @NonNull BoardView bdvBoard,
                                      @NonNull PlayerBottomView pbvPlayer,
                                      @NonNull List<View> boundedViews, @NonNull List<View> fadingViews,
                                      boolean animateTransition) {
        alignBoardView(alignBottom, bdvBoard, pbvPlayer, boundedViews, fadingViews, animateTransition, -1);
    }

    public static void alignBoardView(boolean alignBottom,
                                      @NonNull BoardView bdvBoard,
                                      @NonNull PlayerBottomView pbvPlayer,
                                      @NonNull List<View> boundedViews,
                                      @NonNull List<View> fadingViews,
                                      boolean animateTransition,
                                      int boardWidthPx) {
        if (animateTransition) {
            ConstraintLayout parent = (ConstraintLayout) bdvBoard.getParent();
            TransitionSet transition = new TransitionSet();

            ChangeBounds changeBounds = new ChangeBounds();
            changeBounds.addTarget(bdvBoard);
            changeBounds.addTarget(pbvPlayer);
            for (View boundedView : boundedViews) {
                changeBounds.addTarget(boundedView);
            }
            changeBounds.excludeTarget(R.id.txvPlayerName_vwPlayerBottom, true);
            transition.addTransition(changeBounds);

            if (!fadingViews.isEmpty()) {
                Fade fade = new Fade();
                for (View fadingView : fadingViews) {
                    fade.addTarget(fadingView);
                }
                transition.addTransition(fade);
            }

            transition.setDuration(300);
            TransitionManager.beginDelayedTransition(parent, transition);
        }

        float density = bdvBoard.getResources().getDisplayMetrics().density;
        boolean limitedWidth = alignBottom && boardWidthPx > 0;

        ConstraintLayout.LayoutParams boardParams = (ConstraintLayout.LayoutParams) bdvBoard.getLayoutParams();
        ConstraintLayout.LayoutParams playerViewParams = (ConstraintLayout.LayoutParams) pbvPlayer.getLayoutParams();

        boardParams.width = limitedWidth ? boardWidthPx : ConstraintLayout.LayoutParams.MATCH_CONSTRAINT;

        if (alignBottom) {
            boardParams.verticalBias = 0f;
            playerViewParams.verticalBias = 0f;

            int boardHeight;
            int playerViewHeight;
            if (limitedWidth) {
                boardHeight = Math.round(boardWidthPx * BoardView.HEIGHT_TO_WIDTH_RATIO);
                int pbvWidth = boardWidthPx + Math.round(2 * BOARD_SIDE_MARGIN_DP * density);
                pbvPlayer.measure(
                        View.MeasureSpec.makeMeasureSpec(pbvWidth, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                );
                playerViewHeight = pbvPlayer.getMeasuredHeight();
            } else {
                boardHeight = bdvBoard.getMeasuredHeight();
                playerViewHeight = pbvPlayer.getMeasuredHeight();
            }

            float playerHeaderHeight = boardHeight * BoardView.PLAYER_HEADER_TO_HEIGHT_RATIO;
            int boardMargin = 8;
            int playerViewMargin = boardMargin + 8;

            boardParams.topMargin = (int) (playerHeaderHeight + boardMargin * density);
            playerViewParams.topMargin = (int) (boardHeight - playerViewHeight +
                    playerHeaderHeight * 2 + playerViewMargin * density);
        } else {
            boardParams.verticalBias = 0.5f;
            playerViewParams.verticalBias = 1f;
            boardParams.topMargin = 0;
            playerViewParams.topMargin = 0;
        }
        bdvBoard.setLayoutParams(boardParams);
        pbvPlayer.setLayoutParams(playerViewParams);
    }
}
