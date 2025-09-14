package main;

import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);

    // 1. DeadLock пример
    private static final Object lock1 = new Object();
    private static final Object lock2 = new Object();

    public static void deadLockTest() {
        System.out.println("=== Запуск DeadLock теста ===");

        Thread thread1 = new Thread(() -> {
            synchronized (lock1) {
                System.out.println("Поток 1: захватил lock1");
                try { Thread.sleep(100); } catch (InterruptedException e) {}

                System.out.println("Поток 1: пытается захватить lock2...");
                synchronized (lock2) {
                    System.out.println("Поток 1: захватил lock2");
                }
            }
        });

        Thread thread2 = new Thread(() -> {
            synchronized (lock2) {
                System.out.println("Поток 2: захватил lock2");
                try { Thread.sleep(100); } catch (InterruptedException e) {}

                System.out.println("Поток 2: пытается захватить lock1...");
                synchronized (lock1) {
                    System.out.println("Поток 2: захватил lock1");
                }
            }
        });

        thread1.start();
        thread2.start();

        // Даем время для deadlock
        try { Thread.sleep(2000); } catch (InterruptedException e) {}
        System.out.println("Программа заблокирована (DeadLock)!");
    }

    // 2. LiveLock пример
    private static boolean isThread1Turn = true;

    public static void liveLockTest() {
        System.out.println("\n=== Запуск LiveLock теста ===");

        ExecutorService executor = Executors.newFixedThreadPool(2);

        Runnable task1 = () -> {
            while (!Thread.currentThread().isInterrupted()) {
                if (isThread1Turn) {
                    System.out.println("Поток 1: работает");
                    isThread1Turn = false;
                    try { Thread.sleep(100); } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                } else {
                    try { Thread.sleep(10); } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        };

        Runnable task2 = () -> {
            while (!Thread.currentThread().isInterrupted()) {
                if (!isThread1Turn) {
                    System.out.println("Поток 2: работает");
                    isThread1Turn = true;
                    try { Thread.sleep(100); } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                } else {
                    try { Thread.sleep(10); } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        };

        executor.submit(task1);
        executor.submit(task2);

        // Останавливаем через 3 секунды
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        executor.shutdownNow(); // Посылает interrupt всем потокам
        try {
            if (!executor.awaitTermination(1, TimeUnit.SECONDS)) {
                System.out.println("Потоки не завершились gracefully");
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println("LiveLock тест завершен!");
    }

    // 3. Поочередный вывод 1 и 2
    private static final Object outputLock = new Object();
    private static boolean isOneTurn = true;

    public static void orderedOutputTest() {
        System.out.println("\n=== Запуск поочередного вывода ===");

        // Вариант с wait/notify
        Thread thread1 = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                synchronized (outputLock) {
                    while (!isOneTurn) {
                        try {
                            outputLock.wait();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                    System.out.print("1 ");
                    isOneTurn = false;
                    outputLock.notify();
                }
            }
        });

        Thread thread2 = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                synchronized (outputLock) {
                    while (isOneTurn) {
                        try {
                            outputLock.wait();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                    System.out.print("2 ");
                    isOneTurn = true;
                    outputLock.notify();
                }
            }
        });

        thread1.start();
        thread2.start();

        // Работаем 5 секунд
        try { Thread.sleep(5000); } catch (InterruptedException e) {}
        thread1.interrupt();
        thread2.interrupt();
        System.out.println("\nПоочередный вывод завершен!");
    }

    public static void main(String[] args) {
        int choice = scanner.nextInt();

        System.out.println("Выберите тест для запуска:");
        System.out.println("1 - DeadLock");
        System.out.println("2 - LiveLock");
        System.out.println("3 - Поочередный вывод (wait/notify)");
        System.out.println("4 - Все тесты последовательно");

        switch (choice) {
            case 1 -> deadLockTest();
            case 2 -> liveLockTest();
            case 3 -> orderedOutputTest();
            default -> System.out.println("Неверный выбор");
            }

        scanner.close();
    }
}
