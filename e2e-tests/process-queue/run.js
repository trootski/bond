// Publishes a review through the producer in the running watch-reviews container,
// then runs the Bruno check that the worker enriched and saved it.
const { execFileSync } = require('child_process');

const queueProfile = process.argv[2];
if (!queueProfile) {
  console.error('Usage: node run.js <queue profile>');
  process.exit(1);
}

const reviewMarker = `e2e-${Date.now()}`;
const review = {
  catalog_order: 23,
  title: 'Skyfall',
  review: `<h1>Skyfall Review</h1><p>An excellent Bond film featuring Daniel Craig. [${reviewMarker}]</p>`,
};
const options = { cwd: __dirname, stdio: 'inherit' };

try {
  execFileSync('docker', [
    'compose', '--project-directory', '../..', 'exec', '-T', '-e', `REVIEW_QUEUE=${queueProfile}`,
    'watch-reviews', 'node', 'app/publish-review.js', JSON.stringify(review),
  ], options);
  execFileSync('bru', ['run', '--env', 'nodejs', '--env-var', `reviewMarker=${reviewMarker}`], options);
} catch (err) {
  process.exit(err.status || 1);
}
