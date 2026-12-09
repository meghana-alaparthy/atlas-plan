package com.atlasplan.seed;

import com.atlasplan.model.Project;
import com.atlasplan.model.TaskItem;
import com.atlasplan.model.TeamMember;
import com.atlasplan.repository.ProjectRepository;
import com.atlasplan.repository.TaskRepository;
import com.atlasplan.repository.TeamMemberRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds realistic demo data on first run: generic project names, no real
 * employers or clients, just the shape of work a planning tool has to handle.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final TeamMemberRepository members;

    public DataSeeder(ProjectRepository projects, TaskRepository tasks, TeamMemberRepository members) {
        this.projects = projects;
        this.tasks = tasks;
        this.members = members;
    }

    @Override
    public void run(String... args) {
        if (projects.count() > 0) {
            return; // already seeded
        }

        members.saveAll(List.of(
                new TeamMember("Ava Chen", "Platform", "Backend Engineer", 32),
                new TeamMember("Marcus Webb", "Platform", "Backend Engineer", 32),
                new TeamMember("Priya Nair", "Web", "Frontend Engineer", 28),
                new TeamMember("Diego Ramos", "Web", "Full Stack Engineer", 32),
                new TeamMember("Sara Kim", "Data", "Data Engineer", 24),
                new TeamMember("Tom Okafor", "Mobile", "Mobile Engineer", 32)
        ));

        Project checkout = projects.save(new Project("Checkout Revamp",
                "Rebuild the checkout flow for speed and fewer abandoned carts.", "ACTIVE"));
        Project onboarding = projects.save(new Project("Mobile Onboarding",
                "Shorter, friendlier first-run experience for the mobile app.", "ACTIVE"));
        Project pipeline = projects.save(new Project("Data Pipeline Migration",
                "Move nightly reporting off the legacy batch jobs onto the new pipeline.", "PLANNING"));

        // Checkout Revamp — deliberately overloaded for Ava so the optimizer
        // has a real conflict to surface and a suggestion to make.
        TaskItem api = tasks.save(new TaskItem(checkout.getId(), "Design checkout API",
                "Endpoints for cart, pricing, and payment intent.", "CRITICAL", 20, 2, "Ava Chen", "DONE"));
        TaskItem cartUi = tasks.save(new TaskItem(checkout.getId(), "Build cart UI",
                "React components for the cart and summary steps.", "HIGH", 24, 3, "Priya Nair", "IN_PROGRESS"));
        TaskItem payments = tasks.save(new TaskItem(checkout.getId(), "Integrate payment provider",
                "Wire up the payment provider webhooks and retries.", "CRITICAL", 28, 3, "Ava Chen", "TODO"));
        payments.setDependsOnIds(List.of(api.getId()));
        tasks.save(payments);
        TaskItem loadTest = tasks.save(new TaskItem(checkout.getId(), "Load-test checkout",
                "Simulate peak traffic and fix the slow queries it finds.", "HIGH", 16, 4, "Marcus Webb", "TODO"));
        loadTest.setDependsOnIds(List.of(payments.getId()));
        tasks.save(loadTest);
        TaskItem fraudRules = tasks.save(new TaskItem(checkout.getId(), "Fraud rules review",
                "Review the new fraud rules against recent chargebacks.", "MEDIUM", 12, 4, "Ava Chen", "TODO"));
        fraudRules.setDependsOnIds(List.of(payments.getId()));
        tasks.save(fraudRules);
        tasks.save(new TaskItem(checkout.getId(), "Write checkout runbook",
                "On-call runbook for checkout failures.", "LOW", 8, 5, null, "TODO"));

        // Mobile Onboarding
        TaskItem screens = tasks.save(new TaskItem(onboarding.getId(), "Design onboarding screens",
                "Three-step flow with progress indicator.", "HIGH", 16, 2, "Tom Okafor", "IN_PROGRESS"));
        TaskItem analytics = tasks.save(new TaskItem(onboarding.getId(), "Add onboarding analytics",
                "Track drop-off per step.", "MEDIUM", 10, 3, "Tom Okafor", "TODO"));
        analytics.setDependsOnIds(List.of(screens.getId()));
        tasks.save(analytics);
        tasks.save(new TaskItem(onboarding.getId(), "Localize onboarding copy",
                "Spanish and French strings for all onboarding screens.", "LOW", 12, 4, "Diego Ramos", "TODO"));

        // Data Pipeline Migration
        TaskItem audit = tasks.save(new TaskItem(pipeline.getId(), "Audit legacy batch jobs",
                "Catalog every nightly job, its inputs, and its owner.", "HIGH", 20, 2, "Sara Kim", "TODO"));
        TaskItem schema = tasks.save(new TaskItem(pipeline.getId(), "Design new pipeline schema",
                "Staging tables and idempotency keys for the new pipeline.", "CRITICAL", 24, 3, "Sara Kim", "TODO"));
        schema.setDependsOnIds(List.of(audit.getId()));
        tasks.save(schema);
        TaskItem backfill = tasks.save(new TaskItem(pipeline.getId(), "Backfill historical data",
                "Reprocess the last 12 months into the new tables.", "MEDIUM", 32, 6, "Marcus Webb", "TODO"));
        backfill.setDependsOnIds(List.of(schema.getId()));
        tasks.save(backfill);
    }
}
