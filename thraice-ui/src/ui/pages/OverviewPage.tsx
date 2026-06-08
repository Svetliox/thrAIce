import {PageToolbar} from '../components/PageToolbar'

export function OverviewPage() {
  return (
    <div className="Page">
      <PageToolbar
        title="Overview"
        description={
          <>Live control plane surface for Agents → Policies → Tools → Execution → Audit.</>
        }
      />

      <div className="Grid">
        <section className="Card">
          <h2>Start here</h2>
          <ol className="List">
            <li>Create an Agent and rotate an API key.</li>
            <li>Register a Tool (endpoint + type).</li>
            <li>Allow the Agent to execute the Tool in Policies.</li>
            <li>Execute in Playground; verify behavior in Audit.</li>
          </ol>
        </section>

        <section className="Card">
          <h2>System truth</h2>
          <p className="muted">
            Audit is the source of truth. Default view shows the last 24 hours.
          </p>
        </section>
      </div>
    </div>
  )
}
