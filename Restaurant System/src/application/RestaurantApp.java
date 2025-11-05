package application;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

// OrderItem class for thread communication
class OrderItem {
    private String burger, wrap, side, drink, dessert;

    public OrderItem(String burger, String wrap, String side, String drink, String dessert) {
        this.burger = burger;
        this.wrap = wrap;
        this.side = side;
        this.drink = drink;
        this.dessert = dessert;
    }

    @Override
    public String toString() {
        return "Burger: " + burger + ", Wrap: " + wrap + ", Side: " + side +
                ", Drink: " + drink + ", Dessert: " + dessert;
    }
}

// Shared Restaurant class for thread communication
class Restaurant {
    private final ArrayList<OrderItem> orders = new ArrayList<>();
    private OrderItem currentOrder = null;
    private boolean chefDone = false;

    public synchronized void addOrder(OrderItem order) {
        orders.add(order);
        notifyAll();
    }

    public synchronized OrderItem getNextOrderForChef() {
        while (orders.isEmpty()) {
            try {
                wait();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        currentOrder = orders.remove(0);
        return currentOrder;
    }

    public synchronized void chefFinished() {
        chefDone = true;
        notifyAll();
    }

    public synchronized OrderItem waiterWaitForChef() {
        while (!chefDone) {
            try {
                wait();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        return currentOrder;
    }

    public synchronized void waiterFinished() {
        chefDone = false;
        notifyAll();
    }
}

class Chef extends Thread {
    private final Restaurant restaurant;

    public Chef(Restaurant restaurant) {
        this.restaurant = restaurant;
    }

    public void run() {
        while (true) {
            OrderItem order = restaurant.getNextOrderForChef();
            System.out.println("CHEF is preparing: " + order);
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            System.out.println("CHEF finished preparing: " + order);

            synchronized (restaurant) {
                restaurant.chefFinished();
                try {
                    restaurant.wait();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}

class Waiter extends Thread {
    private final Restaurant restaurant;

    public Waiter(Restaurant restaurant) {
        this.restaurant = restaurant;
    }

    public void run() {
        while (true) {
            OrderItem order;
            synchronized (restaurant) {
                order = restaurant.waiterWaitForChef();
            }

            System.out.println("WAITER is picking up: " + order);
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            System.out.println("WAITER finished delivering: " + order);

            synchronized (restaurant) {
                restaurant.waiterFinished();
            }
        }
    }
}

public class RestaurantApp {
    private static final Restaurant restaurant = new Restaurant();
    private static ArrayList<String> orderList = new ArrayList<>();
    private static JPanel menuPanel;
    private static HashMap<String, String[]> menuItems;
    private static JLabel homeLabel;

    public static void main(String[] args) {
        new Chef(restaurant).start();
        new Waiter(restaurant).start();

        JFrame frame = new JFrame("Restaurant Order System");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 800);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(Color.DARK_GRAY);

        menuItems = new HashMap<>();
        menuItems.put("Burgers", new String[]{"Big Mac123", "Big Mac222", "Big Mac333", "Big Mac444", "Cheeseburger", "Chicken Burger"});
        menuItems.put("Wraps", new String[]{"Veggie Wrap", "Chicken Wrap", "BBQ Wrap"});
        menuItems.put("Sides", new String[]{"Fries", "Onion Rings", "Mozzarella Sticks"});
        menuItems.put("Desserts", new String[]{"Apple Pie", "Ice Cream", "Brownie"});
        menuItems.put("Drinks", new String[]{"Coke", "Sprite", "Fanta"});

        JPanel categoryPanel = new JPanel();
        categoryPanel.setLayout(new BoxLayout(categoryPanel, BoxLayout.Y_AXIS));
        categoryPanel.setBackground(Color.DARK_GRAY);
        categoryPanel.setPreferredSize(new Dimension(220, frame.getHeight()));

        JButton homeButton = new JButton("Home");
        homeButton.setBackground(Color.RED);
        homeButton.setForeground(Color.WHITE);
        homeButton.setMaximumSize(new Dimension(200, 50));
        homeButton.addActionListener(e -> loadHomepage());
        categoryPanel.add(homeButton);

        String[] categories = {"Burgers", "Wraps", "Sides", "Desserts", "Drinks"};
        for (String category : categories) {
            JButton btn = new JButton(category);
            btn.setBackground(Color.DARK_GRAY);
            btn.setForeground(Color.WHITE);
            btn.setMaximumSize(new Dimension(200, 180));
            btn.addActionListener(e -> loadMenu(category));
            categoryPanel.add(btn);
        }
        frame.add(categoryPanel, BorderLayout.WEST);

        menuPanel = new JPanel(new BorderLayout());
        menuPanel.setBackground(Color.GRAY);
        homeLabel = new JLabel("Welcome to McDonald's! Select a category to start ordering.", SwingConstants.CENTER);
        menuPanel.add(homeLabel, BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(menuPanel);
        scrollPane.getViewport().setBackground(Color.GRAY);
        frame.add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(Color.DARK_GRAY);

        JButton checkoutButton = new JButton("Proceed to Checkout");
        checkoutButton.setBackground(Color.RED);
        checkoutButton.setForeground(Color.WHITE);

        checkoutButton.addActionListener(e -> showCheckoutPanel());
        bottomPanel.add(checkoutButton);

        frame.add(bottomPanel, BorderLayout.SOUTH);

        loadHomepage();
        frame.setVisible(true);
    }

    private static void loadHomepage() {
        menuPanel.removeAll();
        homeLabel.setText("Welcome to McDonald's! Select a category to start ordering.");
        menuPanel.add(homeLabel, BorderLayout.CENTER);
        menuPanel.revalidate();
        menuPanel.repaint();
    }

    private static void loadMenu(String category) {
        menuPanel.removeAll();
        menuPanel.setLayout(new GridLayout(0, 2, 10, 10));
        menuPanel.setBackground(Color.GRAY);

        String[] items = menuItems.getOrDefault(category, new String[]{});
        for (String item : items) {
            JButton itemButton = new JButton(item);
            itemButton.setBackground(Color.WHITE);
            itemButton.setForeground(Color.BLACK);
            itemButton.setPreferredSize(new Dimension(180, 100));
            itemButton.addActionListener(e -> addToOrder(item));
            menuPanel.add(itemButton);
        }

        menuPanel.revalidate();
        menuPanel.repaint();
    }

    private static void addToOrder(String item) {
        String quantityStr = JOptionPane.showInputDialog(null, "Enter quantity for: " + item, "Quantity", JOptionPane.PLAIN_MESSAGE);

        if (quantityStr != null) {
            try {
                int quantity = Integer.parseInt(quantityStr);
                if (quantity > 0) {
                    orderList.add(item + " x" + quantity);
                    JOptionPane.showMessageDialog(null, quantity + " x " + item + " added to your order!");
                } else {
                    JOptionPane.showMessageDialog(null, "Please enter a number greater than 0.");
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null, "Invalid number. Please try again.");
            }
        }
    }

    private static void showCheckoutPanel() {
        menuPanel.removeAll();
        menuPanel.setLayout(new BorderLayout());
        menuPanel.setBackground(Color.LIGHT_GRAY);

        JPanel orderPanel = new JPanel();
        orderPanel.setLayout(new BoxLayout(orderPanel, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(orderPanel);
        menuPanel.add(scrollPane, BorderLayout.CENTER);

        for (String item : orderList) {
            JPanel itemPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JLabel itemLabel = new JLabel(item);
            JButton removeButton = new JButton("Remove");

            removeButton.addActionListener(e -> {
                orderList.remove(item);
                showCheckoutPanel();
            });

            itemPanel.add(itemLabel);
            itemPanel.add(removeButton);
            orderPanel.add(itemPanel);
        }

        JPanel bottomPanel = new JPanel();
        JButton goBackButton = new JButton("Go Back");
        goBackButton.addActionListener(e -> loadHomepage());

        JButton confirmButton = new JButton("Confirm Order");
        confirmButton.setBackground(Color.GREEN);
        confirmButton.addActionListener(e -> {
            if (orderList.isEmpty()) {
                JOptionPane.showMessageDialog(null, "Your cart is empty!");
                return;
            }

            String burger = "", wrap = "", side = "", drink = "", dessert = "";
            for (String item : orderList) {
                String baseItem = item.split(" x")[0];
                if (Arrays.asList(menuItems.get("Burgers")).contains(baseItem)) burger = baseItem;
                else if (Arrays.asList(menuItems.get("Wraps")).contains(baseItem)) wrap = baseItem;
                else if (Arrays.asList(menuItems.get("Sides")).contains(baseItem)) side = baseItem;
                else if (Arrays.asList(menuItems.get("Drinks")).contains(baseItem)) drink = baseItem;
                else if (Arrays.asList(menuItems.get("Desserts")).contains(baseItem)) dessert = baseItem;
            }

            restaurant.addOrder(new OrderItem(burger, wrap, side, drink, dessert));
            JOptionPane.showMessageDialog(null, "Order Confirmed: " + String.join(", ", orderList));

            orderList.clear();
            loadHomepage();
        });

        bottomPanel.add(goBackButton);
        bottomPanel.add(confirmButton);
        menuPanel.add(bottomPanel, BorderLayout.SOUTH);

        menuPanel.revalidate();
        menuPanel.repaint();
    }
}
