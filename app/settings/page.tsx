import { LayoutShell } from "@/components/layout-shell";
import { PageContent } from "@/components/page-content";

export default function SettingsPage() {
  return (
    <LayoutShell
      title="Settings"
      description="Configure platform defaults, branding, environments, and operational policies."
    >
      <PageContent
        heading="Platform settings"
        summary="Adjust organization-wide controls, deployment preferences, and notification defaults from a single shared surface."
        metrics={[
          { label: "Env profiles", value: "4" },
          { label: "Alert channels", value: "7" },
          { label: "Policy drafts", value: "2" }
        ]}
        activities={[
          {
            title: "Brand theme updated",
            detail: "Tenant-facing consent pages now use the revised identity palette."
          },
          {
            title: "Webhook endpoint added",
            detail: "Operations notifications now route to the incident management queue."
          },
          {
            title: "Security defaults reviewed",
            detail: "Password and session expiry policy changes are awaiting approval."
          }
        ]}
      />
    </LayoutShell>
  );
}
