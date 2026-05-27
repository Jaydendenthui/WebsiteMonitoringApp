// Import utility classes (Scanner, Map, Random, etc.)
import java.util.*;

// Import concurrency tools (threads, schedulers, thread-safe collections)
import java.util.concurrent.*;


// =======================
// ENUMS (Fixed constants)
// =======================

// Defines how often notifications should be sent
enum NotificationFrequency {
    REALTIME, HOURLY, DAILY, WEEKLY
}

// Defines which channel to use for sending notifications
enum CommunicationChannel {
    EMAIL, SMS, IN_APP
}


// =======================
// DATA MODELS
// =======================

// Represents a user of the system
class User {
    // Private fields (encapsulation)
    private String id;
    private String name;
    private String contactEmail;
    private String contactPhone;

    // Constructor (called when creating a new User object)
    public User(String id, String name, String contactEmail, String contactPhone) {
        this.id = id;
        this.name = name;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
    }

    // Getter methods (used to access private fields safely)
    public String getName() { return name; }
    public String getContactEmail() { return contactEmail; }
    public String getContactPhone() { return contactPhone; }
}


// Represents a subscription to a website
class Subscription {
    private String id;
    private User user;
    private String url;
    private NotificationFrequency frequency;
    private CommunicationChannel channel;

    // Constructor
    public Subscription(User user, String url, NotificationFrequency frequency, CommunicationChannel channel) {
        // Generate a simple ID using current time (modulo to keep it short)
        this.id = String.valueOf(System.currentTimeMillis() % 10000);
        this.user = user;
        this.url = url;
        this.frequency = frequency;
        this.channel = channel;
    }

    // Getters
    public String getId() { return id; }
    public User getUser() { return user; }
    public String getUrl() { return url; }
    public CommunicationChannel getChannel() { return channel; }

    // Converts object into readable string when printed
    @Override
    public String toString() {
        return String.format("[ID: %s] URL: %s | Freq: %s | Channel: %s",
                id, url, frequency, channel);
    }
}


// =======================
// SERVICES
// =======================

// Manages all subscriptions (add, remove, list)
class SubscriptionManager {

    // Thread-safe Map (important because multiple threads access it)
    private final Map<String, Subscription> subscriptions = new ConcurrentHashMap<>();

    // Add a new subscription
    public Subscription add(User user, String url, NotificationFrequency freq, CommunicationChannel channel) {
        Subscription sub = new Subscription(user, url, freq, channel);
        subscriptions.put(sub.getId(), sub); // store in map
        return sub;
    }

    // Remove a subscription by ID
    public boolean cancel(String id) {
        return subscriptions.remove(id) != null; // returns true if removed
    }

    // Get all subscriptions
    public Collection<Subscription> getAll() {
        return subscriptions.values();
    }
}


// Handles sending notifications
class NotificationService {

    // Main method to dispatch notification
    public void dispatch(Subscription sub, String message) {
        System.out.println("\n------------------------------------------------");
        System.out.println("⚡ DISPATCHING NOTIFICATION ⚡");

        // Choose delivery method based on channel
        switch (sub.getChannel()) {
            case EMAIL:
                mockEmailDelivery(sub.getUser(), sub.getUrl(), message);
                break;
            case SMS:
                mockSmsDelivery(sub.getUser(), sub.getUrl(), message);
                break;
            case IN_APP:
                mockInAppDelivery(sub.getUser(), sub.getUrl(), message);
                break;
        }

        System.out.println("------------------------------------------------\n");
        System.out.print("> "); // show CLI prompt again
    }

    // Simulate email sending
    private void mockEmailDelivery(User user, String url, String message) {
        System.out.println("Method : 📧 EMAIL (SMTP Mock)");
        System.out.println("To     : " + user.getContactEmail());
        System.out.println("Subject: Update detected on " + url);
        System.out.println("Body   : Hello " + user.getName() + ",\n" + message);
    }

    // Simulate SMS sending
    private void mockSmsDelivery(User user, String url, String message) {
        System.out.println("Method : 📱 SMS (Mock)");
        System.out.println("To     : " + user.getContactPhone());
        System.out.println("Payload: [Alert] " + url + " updated. " + message);
    }

    // Simulate in-app notification
    private void mockInAppDelivery(User user, String url, String message) {
        System.out.println("Method : 💻 IN-APP (Mock)");
        System.out.println("User   : " + user.getName());
        System.out.println("Popup  : 🔔 " + url + " - " + message);
    }
}


// Background service that checks websites
class WebsiteMonitor {

    private final SubscriptionManager subscriptionManager;
    private final NotificationService notificationService;
    private final ScheduledExecutorService scheduler;

    private final Random random = new Random(); // used to simulate updates

    // Constructor
    public WebsiteMonitor(SubscriptionManager subManager, NotificationService notifService) {
        this.subscriptionManager = subManager;
        this.notificationService = notifService;

        // Create a scheduler with 1 thread
        this.scheduler = Executors.newScheduledThreadPool(1);
    }

    // Start monitoring in background
    public void start() {

        // Run task repeatedly
        scheduler.scheduleAtFixedRate(() -> {

            // Loop through all subscriptions
            for (Subscription sub : subscriptionManager.getAll()) {

                // Simulate checking website
                if (simulateCheck(sub.getUrl())) {

                    // If change detected → send notification
                    notificationService.dispatch(sub, "New content changes detected!");
                }
            }

        }, 5, 10, TimeUnit.SECONDS); // start after 5s, repeat every 10s
    }

    // Stop monitoring
    public void stop() {
        scheduler.shutdown();
    }

    // Simulate a website check (20% chance of change)
    private boolean simulateCheck(String url) {
        return random.nextDouble() < 0.2;
    }
}


// =======================
// MAIN APPLICATION (CLI)
// =======================

public class WebsiteMonitoringApp {

    // Scanner for user input
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        // Create core components
        SubscriptionManager subManager = new SubscriptionManager();
        NotificationService notifService = new NotificationService();
        WebsiteMonitor monitor = new WebsiteMonitor(subManager, notifService);

        // Create a mock user
        User currentUser = new User("U1", "Admin", "admin@example.com", "+1-555-0199");

        // Start background monitoring
        monitor.start();

        // Run CLI menu
        runCLI(subManager, currentUser);

        // Stop system when exiting
        monitor.stop();
        System.out.println("System shutting down. Goodbye!");
        System.exit(0);
    }


    // CLI loop (menu system)
    private static void runCLI(SubscriptionManager subManager, User user) {

        boolean running = true;

        System.out.println("=========================================");
        System.out.println("   Welcome to Website Monitor Tracker    ");
        System.out.println("=========================================");

        // Loop until user exits
        while (running) {

            System.out.println("\nMenu:");
            System.out.println("1. Add Subscription");
            System.out.println("2. View Subscriptions");
            System.out.println("3. Cancel Subscription");
            System.out.println("4. Exit");
            System.out.print("> ");

            String choice = scanner.nextLine();

            // Handle user input
            switch (choice) {
                case "1":
                    addSubscriptionMenu(subManager, user);
                    break;
                case "2":
                    viewSubscriptions(subManager);
                    break;
                case "3":
                    cancelSubscriptionMenu(subManager);
                    break;
                case "4":
                    running = false;
                    break;
                default:
                    System.out.println("Invalid option. Try again.");
            }
        }
    }


    // Menu for adding a subscription
    private static void addSubscriptionMenu(SubscriptionManager subManager, User user) {

        System.out.print("Enter Website URL: ");
        String url = scanner.nextLine();

        System.out.println("Select Channel (1. EMAIL, 2. SMS, 3. IN_APP): ");
        System.out.print("> ");
        String chChoice = scanner.nextLine();

        // Default channel
        CommunicationChannel channel = CommunicationChannel.EMAIL;

        // Map user input to enum
        if (chChoice.equals("2")) channel = CommunicationChannel.SMS;
        if (chChoice.equals("3")) channel = CommunicationChannel.IN_APP;

        // Add subscription
        Subscription sub = subManager.add(user, url, NotificationFrequency.REALTIME, channel);

        System.out.println("✅ Successfully added: " + sub);
    }


    // Display all subscriptions
    private static void viewSubscriptions(SubscriptionManager subManager) {

        Collection<Subscription> subs = subManager.getAll();

        if (subs.isEmpty()) {
            System.out.println("No active subscriptions.");
            return;
        }

        System.out.println("\n--- Active Subscriptions ---");

        for (Subscription sub : subs) {
            System.out.println(sub);
        }
    }


    // Cancel subscription by ID
    private static void cancelSubscriptionMenu(SubscriptionManager subManager) {

        viewSubscriptions(subManager);

        System.out.print("Enter the ID to cancel: ");
        String id = scanner.nextLine();

        if (subManager.cancel(id)) {
            System.out.println("✅ Subscription canceled.");
        } else {
            System.out.println("❌ ID not found.");
        }
    }
}