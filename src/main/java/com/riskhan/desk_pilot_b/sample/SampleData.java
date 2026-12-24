package com.riskhan.desk_pilot_b.sample;

import com.riskhan.desk_pilot_b.auth.dto.CompanySignUpRequest;
import com.riskhan.desk_pilot_b.auth.dto.RegisterRequest;
import com.riskhan.desk_pilot_b.auth.service.AuthService;
import com.riskhan.desk_pilot_b.category.dto.CategoryRequest;
import com.riskhan.desk_pilot_b.category.service.CategoryService;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.message.dto.MessageRequest;
import com.riskhan.desk_pilot_b.message.service.MessageService;
import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import com.riskhan.desk_pilot_b.sla.service.SlaChecker;
import com.riskhan.desk_pilot_b.tenant.repository.TenantRepository;
import com.riskhan.desk_pilot_b.ticket.dto.CreateTicketRequest;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import com.riskhan.desk_pilot_b.ticket.service.TicketService;
import com.riskhan.desk_pilot_b.user.dto.CreateStaffRequest;
import com.riskhan.desk_pilot_b.user.dto.StaffRole;
import com.riskhan.desk_pilot_b.user.dto.UserResponse;
import com.riskhan.desk_pilot_b.user.entity.Role;
import com.riskhan.desk_pilot_b.user.service.UserService;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Fills an empty database with a demo company when the app starts (SPEC section 8). */
@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
public class SampleData implements ApplicationRunner {

    public static final String PASSWORD = "Demo12345";

    private static final List<String> TABLES_WITH_CREATED_AT =
            List.of("users", "categories", "messages", "ratings", "notifications", "audit_log");

    private final TenantRepository tenantRepository;
    private final AuthService authService;
    private final UserService userService;
    private final CategoryService categoryService;
    private final TicketService ticketService;
    private final MessageService messageService;
    private final SlaChecker slaChecker;
    private final EntityManager entityManager;

    @Value("${app.sample-data}")
    private boolean enabled;

    @Override
    public void run(ApplicationArguments args) {
        if (enabled && tenantRepository.count() == 0) {
            load("DEMO");
            log.info("Sample data loaded. Log in with company code DEMO, admin@demo.lk and password {}", PASSWORD);
        }
    }

    public void load(String companyCode) {
        new Story(companyCode).tell();
    }

    /**
     * About a week at one company, told in order through the normal services, so events, SLA times, notifications
     * and the audit log are all real. Between the steps, {@link #pass} lets time go by.
     */
    private class Story {

        private final String companyCode;
        private final CurrentUser admin;
        private final List<UUID> tickets = new ArrayList<>();

        Story(String companyCode) {
            this.companyCode = companyCode;
            this.admin = currentUser(authService.signUpCompany(new CompanySignUpRequest(
                    "Demo Telecom", companyCode, "Demo Admin", "admin@demo.lk", PASSWORD)).user());
        }

        void tell() {
            UUID internet = category("Internet connection", Priority.HIGH);
            UUID billing = category("Billing", Priority.MEDIUM);
            UUID general = category("General question", Priority.LOW);
            CurrentUser leader = staff("Demo Leader", "leader@demo.lk", StaffRole.TEAM_LEADER, Set.of());
            CurrentUser agent1 = staff("Demo Agent One", "agent1@demo.lk", StaffRole.AGENT, Set.of());
            CurrentUser agent2 = staff("Demo Agent Two", "agent2@demo.lk", StaffRole.AGENT, Set.of(billing));
            CurrentUser customer1 = customer("Demo Customer", "customer@demo.lk");
            CurrentUser customer2 = customer("Second Customer", "customer2@demo.lk");
            pass(Duration.ofHours(20));

            // Resolved too late, so it was escalated and got a low rating
            UUID slow = ticket(customer1, internet, "Slow connection every evening",
                    "The speed drops to almost nothing after 7 pm. In the morning it is fine.");
            pass(Duration.ofHours(2));
            reply(assignee(slow), slow, "Thank you for telling us. We are checking the line in your area.");
            pass(Duration.ofHours(23));
            reply(customer1, slow, "It was slow again last night. Is there any news?");
            pass(Duration.ofHours(3));
            reply(assignee(slow), slow, "We replaced a faulty part near your home. The speed is back to normal.");
            status(assignee(slow), slow, TicketStatus.RESOLVED);
            pass(Duration.ofHours(1));
            ticketService.rate(slow, new RatingDto(2, "It works now, but it took too long."), customer1);

            // Answered and resolved quickly
            UUID password = ticket(customer2, general, "Password reset not working",
                    "The link in the reset email does not open.");
            pass(Duration.ofMinutes(40));
            reply(assignee(password), password, "Sorry about that. We sent you a new link, please try it.");
            pass(Duration.ofHours(2));
            reply(customer2, password, "The new link works. Thank you!");
            status(assignee(password), password, TicketStatus.RESOLVED);
            pass(Duration.ofMinutes(20));
            ticketService.rate(password, new RatingDto(5, "Fast and friendly."), customer2);

            // The SLA timer was paused for a day while the customer looked for the bill
            UUID addOn = ticket(customer1, billing, "Charged for an add-on I cancelled",
                    "I cancelled the sports add-on last month, but it is still on my bill.");
            pass(Duration.ofHours(1));
            reply(assignee(addOn), addOn, "Could you send us the number of the bill, please?");
            status(assignee(addOn), addOn, TicketStatus.WAITING_ON_CUSTOMER);
            pass(Duration.ofHours(26));
            reply(customer1, addOn, "The bill number is INV-20418.");
            pass(Duration.ofHours(3));
            reply(assignee(addOn), addOn, "Thank you. We removed the add-on, and your next bill will be lower.");
            status(assignee(addOn), addOn, TicketStatus.RESOLVED);
            pass(Duration.ofHours(4));
            ticketService.rate(addOn, new RatingDto(4, null), customer1);
            pass(Duration.ofHours(30));

            // From here on, the tickets are still open or can still be rated
            UUID appLogin = ticket(customer2, general, "The app logs me out all the time",
                    "I have to log in again every few minutes.");
            pass(Duration.ofHours(1));
            reply(assignee(appLogin), appLogin, "Which phone do you use, and which version of the app?");
            status(assignee(appLogin), appLogin, TicketStatus.WAITING_ON_CUSTOMER);
            pass(Duration.ofHours(12));

            UUID changePackage = ticket(customer1, general, "How do I change my package?",
                    "I want to move to a bigger data package from next month.");
            pass(Duration.ofHours(1));
            reply(assignee(changePackage), changePackage, "You can change it in the app under My package.");
            status(assignee(changePackage), changePackage, TicketStatus.RESOLVED);
            pass(Duration.ofMinutes(30));

            UUID chargedTwice = ticket(customer1, billing, "Charged twice this month",
                    "This month's bill was charged twice to my card. Please refund one payment.");
            pass(Duration.ofMinutes(30));

            // Nobody answers this one within the 4 hours for HIGH, so it is escalated
            UUID down = ticket(customer2, internet, "Internet has been down since morning",
                    "No connection since 8 am, and I work from home. This is the third time this month!");
            ticketService.saveTriage(down, admin.tenantId(), null, null, true);
            pass(Duration.ofHours(1));
            reply(assignee(chargedTwice), chargedTwice, "Sorry about that. We are checking both payments now.");
            note(assignee(chargedTwice), chargedTwice, "Duplicate payment confirmed. The refund needs approval.");
            note(leader, chargedTwice, "Approved. Please send the refund today.");
            pass(Duration.ofHours(3).plusMinutes(5));

            // In the wrong category, so the AI suggestion has something to correct
            UUID wrongBill = ticket(customer2, general, "Wrong amount on my last bill",
                    "My last bill is much higher than my package price. Can you check it?");
            ticketService.saveTriage(wrongBill, admin.tenantId(), billing, Priority.MEDIUM, false);
            pass(Duration.ofMinutes(15));

            // Both agents are away, so this one waits in the queue until someone takes it
            setAvailable(false, agent1, agent2);
            ticket(customer1, general, "Can I keep my router when I move?",
                    "I am moving to a new house next month and want to keep the same router.");
            setAvailable(true, agent1, agent2);
            pass(Duration.ofMinutes(5));
        }

        private UUID category(String name, Priority priority) {
            return categoryService.create(new CategoryRequest(name, priority), admin).id();
        }

        private CurrentUser staff(String name, String email, StaffRole role, Set<UUID> categoryIds) {
            UUID id = userService.createStaff(
                    new CreateStaffRequest(name, email, PASSWORD, role, categoryIds), admin).id();
            return new CurrentUser(id, admin.tenantId(), role.toRole());
        }

        private CurrentUser customer(String name, String email) {
            return currentUser(authService.register(new RegisterRequest(companyCode, name, email, PASSWORD)).user());
        }

        private void setAvailable(boolean available, CurrentUser... agents) {
            for (CurrentUser agent : agents) {
                userService.setAvailable(agent.id(), available, agent.tenantId());
            }
        }

        private UUID ticket(CurrentUser customer, UUID categoryId, String subject, String description) {
            UUID id = ticketService.create(
                    new CreateTicketRequest(subject, description, categoryId, null), List.of(), customer)
                    .ticket().id();
            tickets.add(id);
            return id;
        }

        private CurrentUser assignee(UUID ticketId) {
            return new CurrentUser(ticketService.get(ticketId, admin).assigneeId(), admin.tenantId(), Role.AGENT);
        }

        private void reply(CurrentUser author, UUID ticketId, String text) {
            messageService.add(ticketId, new MessageRequest(text, false), List.of(), author);
        }

        private void note(CurrentUser author, UUID ticketId, String text) {
            messageService.add(ticketId, new MessageRequest(text, true), List.of(), author);
        }

        private void status(CurrentUser user, UUID ticketId, TicketStatus status) {
            ticketService.changeStatus(ticketId, status, user);
        }

        /** Moves everything so far into the past, then checks the deadlines as the SLA job would have done. */
        private void pass(Duration time) {
            entityManager.flush();
            TABLES_WITH_CREATED_AT.forEach(table -> moveBack(table, time, "created_at"));
            moveBack("tickets", time, "created_at", "updated_at", "first_response_due_at", "resolution_due_at",
                    "first_responded_at", "resolved_at", "paused_at", "sla_warned_at", "escalated_at");
            entityManager.clear(); // the loaded entities still have the old times
            tickets.forEach(id -> slaChecker.check(id, Instant.now()));
        }

        private void moveBack(String table, Duration time, String... columns) {
            List<String> changes = new ArrayList<>();
            for (String column : columns) {
                changes.add(column + " = " + column + " - :seconds * interval '1 second'");
            }
            entityManager.createNativeQuery(
                            "update " + table + " set " + String.join(", ", changes) + " where tenant_id = :tenantId")
                    .setParameter("seconds", time.toSeconds())
                    .setParameter("tenantId", admin.tenantId())
                    .executeUpdate();
        }
    }

    private static CurrentUser currentUser(UserResponse user) {
        return new CurrentUser(user.id(), user.tenantId(), user.role());
    }
}
