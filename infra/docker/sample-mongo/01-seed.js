// Runs once on first start, against MONGO_INITDB_DATABASE ("shop").
const shop = db.getSiblingDB("shop");

shop.users.insertMany(
  Array.from({ length: 200 }, (_, i) => ({
    email: `user${i}@example.com`,
    profile: { name: `User ${i}`, tags: i % 2 ? ["beta"] : [] },
    createdAt: new Date(Date.now() - i * 86400000),
  })),
);
const userIds = shop.users
  .find({}, { _id: 1 })
  .toArray()
  .map((u) => u._id);

shop.orders.insertMany(
  Array.from({ length: 1000 }, (_, i) => ({
    userId: userIds[i % userIds.length],
    items: [{ sku: `SKU-${i % 50}`, qty: 1 + (i % 3) }],
    // Deliberately inconsistent type on some documents, for schema-inference testing.
    total: i % 10 === 0 ? String(i * 3) : i * 3,
    status: ["PENDING", "PAID", "SHIPPED"][i % 3],
  })),
);
shop.orders.createIndex({ userId: 1 });

// The account DBMind should be given: read-only plus monitoring.
db.getSiblingDB("admin").createUser({
  user: "dbmind_reader",
  pwd: "reader",
  roles: [
    { role: "read", db: "shop" },
    { role: "clusterMonitor", db: "admin" },
  ],
});
