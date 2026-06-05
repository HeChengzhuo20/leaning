package controller;

import model.Direction;
import model.MapModel;
import view.FrameUtil;
import view.game.*;
import view.login.User;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.net.SocketException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.List;


/**
 * It is a bridge to combine GamePanel(view) and MapMatrix(model) in one game.
 * You can design several methods about the game logic in this class.
 */
public class GameController {
    private final GamePanel view;
    private final MapModel model;
  //  WinFrame win = new WinFrame(600, 450);
    private WinFrame win;
    int[][]map;
    private ArrayList<int[][]> record;

    //移动动画
    private int animationSteps=10;
    private int currentStep=0;
    private Timer animationTimer;
    private ASTarSolver asTarSolver;
    private boolean isAnimating=false;
//联机系统




    public GameController(GamePanel view, MapModel model,WinFrame win) {
        record = new ArrayList<int[][]>();
        this.view = view;
        this.model = model;
        this.win = win;
        view.setController(this);
       map = new int[model.getHeight()][model.getWidth()];
        for (int i = 0; i < map.length; i++) {
            for (int j = 0; j < map[0].length; j++) {
                map[i][j] = model.getId(i, j);
            }
        }
        this.add1(map);

        //联机系统

    }

    public void restartGame() {
        int[][] map1 = new int[map.length][map[0].length];
        for (int i = 0; i < map1.length; i++) {
            for (int j = 0; j < map1[0].length; j++) {
                map1[i][j] = map[i][j];
            }
        }
        if(win.getGameFrame().getI()==1){
            win.getGameFrame().setRemainingSeconds(150);
        }else{win.getGameFrame().setSeconds(0);}

        win.getGameFrame().setAis(0);win.getGameFrame().setPause(0);
        win.getGameFrame().getSolveBtn().setVisible(true);
        win.getGameFrame().getPauseBtn().setVisible(false);

    win.getGameFrame().getTimer().start();
        model.setMatrix(map1);
        view.removeAll();
        view.getBoxes().clear();
        view.setSelectedBox(null);
        view.initialGame();
        view.repaint();


        System.out.println("Do restart game here");

        view.setSteps(0);
        view.getStepLabel().setText(String.format("Step: %d", 0));
        record.clear();
        this.add1(map);
        win.getGameFrame().setWaters(2);



    }



    public boolean doMove(int row, int col, Direction direction) {
        if (isAnimating) {
            return false;
        }
        if (model.getId(row, col) == 5) {return false;}

        if (model.getId(row, col) == 1) {
            int nextRow = row + direction.getRow();
            int nextCol = col + direction.getCol();
            if (model.checkInHeightSize(nextRow) && model.checkInWidthSize(nextCol)) {
                if (model.getId(nextRow, nextCol) == 0) {
                    //联机功能


                    //
                    this.setViewSteps();

                    currentStep = 0;
                    animationTimer = new Timer(10, e -> {
                        isAnimating = true;

                        if (currentStep > animationSteps) {
                            animationTimer.stop();
                            isAnimating = false;
                            model.getMatrix()[row][col] = 0;
                            model.getMatrix()[nextRow][nextCol] = 1;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            this.add1(model.getMatrix());
                            return;
                        }
                        double progress = (double) currentStep / (double) animationSteps;
                        int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                        int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                        BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                        box.setLocation(y, x);
                        // box. repaint();
                        //  box.getParent().repaint();
                        currentStep++;
                    });
                    animationTimer.start();









                   /* model.getMatrix()[row][col] = 0;
                    model.getMatrix()[nextRow][nextCol] = 1;
                    BoxComponent box = view.getSelectedBox();
                    box.setRow(nextRow);
                    box.setCol(nextCol);*/
                    //box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                    // box.repaint();
                    /*   this.add1(model.getMatrix());*/


                    return true;
                }
            }
        }
        if (model.getId(row, col) == 2) {
            int nextRow = row + direction.getRow();
            int nextCol = col + direction.getCol();
            if (model.checkInHeightSize(nextRow) && model.checkInWidthSize(nextCol) && model.checkInWidthSize(nextCol + 1)) {
                switch (direction) {
                    case UP, DOWN:
                        if (model.getId(nextRow, nextCol) == 0 && model.getId(nextRow, nextCol + 1) == 0) {
                            //联机功能


                            //
                            this.setViewSteps();
                            currentStep = 0;

                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;

                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[row][col] = 0;
                            model.getMatrix()[row][col + 1] = 0;
                            model.getMatrix()[nextRow][nextCol + 1] = 2;
                            model.getMatrix()[nextRow][nextCol] = 2;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            // box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            // box.repaint();
                            this.add1(model.getMatrix());


                            return true;
                        } else break;
                    case LEFT:
                        if (model.getId(nextRow, nextCol) == 0) {
                            //联机功能


                            //
                            this.setViewSteps();
                            currentStep = 0;

                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;

                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[nextRow][nextCol] = 2;

                            model.getMatrix()[row][col + 1] = 0;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            //box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            //box.repaint();
                            this.add1(model.getMatrix());


                            return true;
                        } else break;
                    case RIGHT:
                        if (model.getId(nextRow, nextCol + 1) == 0) {
                            //联机功能




                            //
                            this.setViewSteps();
                            currentStep = 0;
                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;

                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[nextRow][nextCol + 1] = 2;

                            model.getMatrix()[row][col] = 0;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            // box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            // box.repaint();
                            this.add1(model.getMatrix());
                            return true;
                        } else break;
                    default:
                        throw new IllegalStateException("Unexpected value: " + direction);
                }
            }
        }
        if (model.getId(row, col) == 3) {
            int nextRow = row + direction.getRow();
            int nextCol = col + direction.getCol();
            if (model.checkInHeightSize(nextRow) && model.checkInWidthSize(nextCol) && model.checkInHeightSize(nextRow + 1)) {
                switch (direction) {
                    case UP:
                        if (model.getId(nextRow, nextCol) == 0) {
                            //联机功能


                            //
                            this.setViewSteps();
                            currentStep = 0;
                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;
                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[nextRow][nextCol] = 3;

                            model.getMatrix()[row + 1][col] = 0;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            // box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            //box.repaint();
                            this.add1(model.getMatrix());
                            return true;
                        } else break;
                    case DOWN:
                        if (model.getId(nextRow + 1, nextCol) == 0) {
                            //联机功能

                            //
                            this.setViewSteps();
                            currentStep = 0;
                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;
                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[row][col] = 0;


                            model.getMatrix()[nextRow + 1][nextCol] = 3;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            //box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            //box.repaint();
                            this.add1(model.getMatrix());
                            return true;
                        } else break;
                    case LEFT:
                        if (model.getId(nextRow, nextCol) == 0 && model.getId(nextRow + 1, nextCol) == 0) {
                            //联机功能


                            //
                            this.setViewSteps();
                            currentStep = 0;
                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;
                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[nextRow + 1][nextCol] = 3;
                            model.getMatrix()[nextRow][nextCol] = 3;
                            model.getMatrix()[row + 1][col] = 0;
                            model.getMatrix()[row][col] = 0;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            //box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            //  box.repaint();
                            this.add1(model.getMatrix());
                            return true;
                        } else break;
                    case RIGHT:
                        if (model.getId(nextRow, nextCol) == 0 && model.getId(nextRow + 1, nextCol) == 0) {
                            //联机功能



                            //
                            this.setViewSteps();
                            currentStep = 0;
                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;
                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[nextRow + 1][nextCol] = 3;
                            model.getMatrix()[nextRow][nextCol] = 3;
                            model.getMatrix()[row][col] = 0;
                            model.getMatrix()[row + 1][col] = 0;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            //   box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            //  box.repaint();
                            this.add1(model.getMatrix());
                            return true;
                        } else break;
                }
            }

        }
        if (model.getId(row, col) == 4) {
            int nextRow = row + direction.getRow();
            int nextCol = col + direction.getCol();
            if (model.checkInHeightSize(nextRow) && model.checkInWidthSize(nextCol) && model.checkInHeightSize(nextRow + 1) && model.checkInWidthSize(nextCol + 1)) {
                switch (direction) {
                    case UP:
                        if (model.getId(nextRow, nextCol) == 0 && model.getId(nextRow, nextCol + 1) == 0) {
                            //联机功能

                            //
                            this.setViewSteps();
                            currentStep = 0;
                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;
                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[nextRow][nextCol] = 4;
                            model.getMatrix()[nextRow][nextCol + 1] = 4;
                            model.getMatrix()[row + 1][col] = 0;
                            model.getMatrix()[row + 1][col + 1] = 0;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            //box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            // box.repaint();
                            if (model.getId(model.getHeight() - 1, 1) == 4 && model.getId(model.getHeight() - 1, 2) == 4) {
                                win.setVisible(true);
                                win.getGameFrame().setVisible(false);
                                win.getStepLabel().setText(String.format("Step: %d", view.getSteps()));
                                if (win.getGameFrame().getI() == 1) {
                                    win.getTimeLabel().setText(formatTime(150 - win.getGameFrame().getRemainingSeconds()));
                                } else {
                                    win.getTimeLabel().setText(formatTime(win.getGameFrame().getSeconds()));
                                }
                            }
                            this.add1(model.getMatrix());
                            return true;
                        } else break;
                    case DOWN:
                        if (model.getId(nextRow + 1, nextCol) == 0 && model.getId(nextRow + 1, nextCol + 1) == 0) {

                            //联机功能


                            //
                            this.setViewSteps();
                            currentStep = 0;
                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;
                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[nextRow + 1][nextCol] = 4;
                            model.getMatrix()[nextRow + 1][nextCol + 1] = 4;
                            model.getMatrix()[row][col] = 0;
                            model.getMatrix()[row][col + 1] = 0;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            //box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            // box.repaint();
                            if (model.getId(model.getHeight() - 1, 1) == 4 && model.getId(model.getHeight() - 1, 2) == 4) {
                                win.setVisible(true);
                                win.getGameFrame().setVisible(false);
                                win.getStepLabel().setText(String.format("Step: %d", view.getSteps()));
                                if (win.getGameFrame().getI() == 1) {
                                    win.getTimeLabel().setText(formatTime(150 - win.getGameFrame().getRemainingSeconds()));
                                } else {
                                    win.getTimeLabel().setText(formatTime(win.getGameFrame().getSeconds()));
                                }
                            }
                            this.add1(model.getMatrix());
                            return true;
                        } else break;
                    case LEFT:
                        if (model.getId(nextRow, nextCol) == 0 && model.getId(nextRow + 1, nextCol) == 0) {

                            //联机功能



                            //
                            this.setViewSteps();
                            currentStep = 0;
                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;
                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[nextRow][nextCol] = 4;
                            model.getMatrix()[nextRow + 1][nextCol] = 4;
                            model.getMatrix()[row][col + 1] = 0;
                            model.getMatrix()[row + 1][col + 1] = 0;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            // box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            // box.repaint();
                            if (model.getId(model.getHeight() - 1, 1) == 4 && model.getId(model.getHeight() - 1, 2) == 4) {
                                win.setVisible(true);
                                win.getGameFrame().setVisible(false);
                                win.getStepLabel().setText(String.format("Step: %d", view.getSteps()));
                                if (win.getGameFrame().getI() == 1) {
                                    win.getTimeLabel().setText(formatTime(150 - win.getGameFrame().getRemainingSeconds()));
                                } else {
                                    win.getTimeLabel().setText(formatTime(win.getGameFrame().getSeconds()));
                                }
                            }
                            this.add1(model.getMatrix());
                            return true;
                        } else break;
                    case RIGHT:
                        if (model.getId(nextRow, nextCol + 1) == 0 && model.getId(nextRow + 1, nextCol + 1) == 0) {

                            //联机功能



                            //
                            this.setViewSteps();
                            currentStep = 0;
                            animationTimer = new Timer(10, e -> {
                                isAnimating = true;
                                if (currentStep > animationSteps) {
                                    animationTimer.stop();
                                    isAnimating = false;
                                    return;
                                }
                                double progress = (double) currentStep / (double) animationSteps;
                                int x = (int) ((nextRow - row) * progress * (view.getGRID_SIZE()) + row * (view.getGRID_SIZE()) + 2);
                                int y = (int) (((nextCol - col) * progress + col) * (view.getGRID_SIZE()) + 2);
                                BoxComponent box = view.getSelectedBox();
                       /* box.setRow(x);
                        box.setCol(y);*/
                                box.setLocation(y, x);
                                box.repaint();
                                box.getParent().repaint();
                                currentStep++;
                            });
                            animationTimer.start();


                            model.getMatrix()[nextRow][nextCol + 1] = 4;
                            model.getMatrix()[nextRow + 1][nextCol + 1] = 4;
                            model.getMatrix()[row][col] = 0;
                            model.getMatrix()[row + 1][col] = 0;
                            BoxComponent box = view.getSelectedBox();
                            box.setRow(nextRow);
                            box.setCol(nextCol);
                            //box.setLocation(box.getCol() * view.getGRID_SIZE() + 2, box.getRow() * view.getGRID_SIZE() + 2);
                            //box.repaint();
                            if (model.getId(model.getHeight() - 1, 1) == 4 && model.getId(model.getHeight() - 1, 2) == 4) {
                                win.setVisible(true);
                                win.getGameFrame().setVisible(false);
                                win.getStepLabel().setText(String.format("Step: %d", view.getSteps()));
                                if (win.getGameFrame().getI() == 1) {
                                    win.getTimeLabel().setText(formatTime(150 - win.getGameFrame().getRemainingSeconds()));
                                } else {
                                    win.getTimeLabel().setText(formatTime(win.getGameFrame().getSeconds()));
                                }
                            }
                            this.add1(model.getMatrix());
                            return true;
                        } else break;
                }
            }
        }


        return false;
    }











    public GamePanel getView() {
        return view;
    }
    //添加数组
    public void add1(int[][] a){
        int[][] b = new int[a.length][a[0].length];
        for(int i=0;i<a.length;i++){
            for(int j=0;j<a[i].length;j++){
                b[i][j] = a[i][j];
            }
        }
        record.add(b);
        b=null;
    }
    public int[][] revoke(int i){
        if (i - 1 >= 0) {


       int[][] a=record.get(i-1);
        record.remove(i);
       return a;   }
    return null;}


    private String formatTime(int seconds) {
        int minutes = seconds / 60;
        int sec=seconds % 60;
        return String.format("TIME：%02d:%02d", minutes, sec);

    }

//ai
/*public void autoSolve() {
       asTarSolver=new ASTarSolver(model);
    List<int[][]> solution =asTarSolver.solve();
    new Thread(() -> {
        for (int[][] stepState : solution) {
            // 查找被移动方块的主坐标
            Block movedBlock = findChangedBlock(model.getMatrix(), stepState);
            if (movedBlock != null) {
                // 根据主坐标查找对应的 BoxComponent
                BoxComponent box =findBoxByPosition(movedBlock.row, movedBlock.col);
                if (box != null) {
                    System.out.println(1111111);
                    SwingUtilities.invokeLater(() -> {
                        view.setSelectedBox(box);
                        box.setSelected(true);
                        doMove(box.getRow(), box.getCol(), movedBlock.getDirection());
                    });
                    try { Thread.sleep(800); } catch (InterruptedException e) {}
                }
            }
        }
    }).start();
}*/public void autoSolve() {
    List<Node> solution = new ASTarSolver(model).solve();



    // 返回的是 Node 列表
    if (solution == null) {
        JOptionPane.showMessageDialog(null, "No solution！");win.getGameFrame().getPauseBtn().setVisible(false);
        win.getGameFrame().getSolveBtn().setVisible(true);
        win.getGameFrame().setAis(0);
        return;
    }else{
        win.getGameFrame().getPauseBtn().setVisible(true);
        win.getGameFrame().getSolveBtn().setVisible(false);
    }

    new Thread(() -> {
        ArrayList<Node> solution1 = new ArrayList<>();
        for (Node n : solution) {
            solution1.add(n);
        }
        for(int i = 0; i < solution1.size()/2; i++) {
            Node n1=solution1.get(i);
            solution1.set(i,solution1.get(solution1.size()-1-i));
            solution1.set(solution1.size()-1-i, n1);
        }

        for(int i = 0; i < solution1.size(); i++) {
           if (win.getGameFrame().getPause()!=1){return;}


            Node stepNode = solution1.get(i);
            // 直接从 Node 中获取移动方向和主坐标
            Direction moveDir = stepNode.getMoveDir();
            int movedRow = stepNode.getMovedRow();
            int movedCol = stepNode.getMovedCol();

            // 根据主坐标查找对应的 BoxComponent
            BoxComponent box = findBoxByPosition(movedRow, movedCol);
            if (box != null) {
                SwingUtilities.invokeLater(() -> {
                    view.setSelectedBox(box);
                  // box.setSelected(true);
                    doMove(box.getRow(), box.getCol(), moveDir);
                    //box.setSelected(false);
                   // 使用 Node 中的方向
                }); try {
                    Thread.sleep(300);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }


                // 等待动画完成

            }
        }win.getGameFrame().setAis(0);
    }).start();
}


    private Block findChangedBlock(int[][] oldState, int[][] newState) {
        List<Block> oldBlocks = asTarSolver.identifyBlocks(oldState); // 需要实现 identifyBlocks 方法
        List<Block> newBlocks = asTarSolver.identifyBlocks(newState);

        // 查找位置变化的方块
        for (Block newBlock : newBlocks) {
            boolean found = false;
            for (Block oldBlock : oldBlocks) {
                if (newBlock.id == oldBlock.id &&
                        (newBlock.row != oldBlock.row || newBlock.col != oldBlock.col)&&newBlock.getDirection()!=null) {
                    return newBlock;
                }
            }
        }
        return null;
    }


    private BoxComponent findBoxByPosition(int row, int col) {
        for (BoxComponent box : view.getBoxes()) {
            if (box.getRow() == row && box.getCol() == col) {
                return box;
            }
        }
        return null;
    }


    private void setViewSteps() {
    int steps = view.getSteps()+1;
    view.afterMove();
  view.setSteps(steps);}

    public void savegame(User user) {
        int[][] map=model.getMatrix();
        String[] steps={String.format("%d",view.getSteps())};
        String[]water={String.format("%d",win.getGameFrame().getWaters())};
        String[]type={String.format("%d",win.getGameFrame().getI())};
        String[]time={String.format("%d",win.getGameFrame().getSeconds())};
        String[]timeRemain={String.format("%d",win.getGameFrame().getRemainingSeconds())};
        String[]props={String.format("%d",win.getLoginFrame().getStartFrame().getProps())};
        List<String>gameData=new ArrayList<>();
        StringBuilder sb=new StringBuilder();
        for(int[]line:map){
            for(int value:line){
                sb.append(value).append(" ");
            }
            gameData.add(sb.toString());
            sb.setLength(0);//清空string builder
        }
        for(String str:gameData){
            System.out.println(str);
        }
        String path=String.format("save/%s",user.getUsername());
        File file=new File(path);
        file.mkdirs();
        try {
            Files.write(Path.of(path+"/data.txt"),gameData);
            Files.write(Path.of(path+"/steps.txt"), List.of(steps));
            Files.write(Path.of(path+"/water.txt"), List.of(water));
            Files.write(Path.of(path+"/type.txt"), List.of(type));
            Files.write(Path.of(path+"/time.txt"), List.of(time));
            Files.write(Path.of(path+"/timeRemain.txt"), List.of(timeRemain));
            Files.write(Path.of(path+"/props.txt"), List.of(props));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        String path1=String.format("backup/%s",user.getUsername());
        File file1=new File(path1);
        file1.mkdirs();
        try {
            Files.write(Path.of(path1+"/data.txt"),gameData);
            Files.write(Path.of(path1+"/steps.txt"), List.of(steps));
            Files.write(Path.of(path1+"/water.txt"), List.of(water));
            Files.write(Path.of(path1+"/type.txt"), List.of(type));
            Files.write(Path.of(path1+"/time.txt"), List.of(time));
            Files.write(Path.of(path1+"/timeRemain.txt"), List.of(timeRemain));
            Files.write(Path.of(path1+"/props.txt"), List.of(props));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }



    /*public List<int[][]> solveWithASTar() {
        ASTarSolver solver = new ASTarSolver(model);
        List<int[][]> solution = solver.solve();
        if (solution != null) {
            solution.remove(0); // 移除初始状态
        }
        return solution;
    }*/


//联机功能



//todo: add other methods such as loadGame, saveGame...

}
