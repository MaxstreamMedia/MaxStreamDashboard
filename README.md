<p align="center">
  <img src="src/main/resources/icons/maxstream-dashboard.png" alt="MaxStream Dashboard" width="96" />
</p>

<h1 align="center">MaxStream Dashboard</h1>

<p align="center">
  Desktop operations console for managing MaxStream users, subscription plans, synced profiles, Stremio/Cloudstream/Nuvio Addon Store, and 1-click TV login approvals.
</p>

<p align="center">
  <a href="https://github.com/MaxstreamMedia/MaxStreamDashboard/actions">GitHub Actions Builds</a>
</p>

## Features

- **Users & Subscription Plans:** Create/manage accounts, assign plan presets (`free`, `base_29`, `plus_39`, `family_59`, `admin`), and toggle BYOC / custom extension permissions.
- **Unified Addon & Extension Store:** Browse and live-sync Stremio addons, Cloudstream `.cs3` repositories, and Nuvio JS extensions, then drag-and-drop or click **Activate** onto any user's profile.
- **Profiles & Addons Management:** Enable/disable or remove active addons and extension repos per user profile.
- **1-Click TV Login Approver:** Approve pending Android TV QR / short codes directly from Overview.

## Build Windows MSI

```bash
./gradlew :packageMsi
```
