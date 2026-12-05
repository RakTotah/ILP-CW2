import json, requests, tqdm, time, matplotlib.pyplot as plt, os

base = "http://localhost:8080/"

posts = []
queries = []

for i in tqdm.tqdm(range(10000)):
    t1 = time.time()
    r = requests.post(f"{base}/dispatch/manifests", headers={"Content-Type" : "application/json"}, data=json.dumps({
        "manifestNo": f"6d5c4b3a-2f1e-4d0c-9b8a-7f6e5d4c3b2a{i}",
        "carrier": { "carrierId": "ierhjgoierjgerg", "name": "Campus Couriers", "contactEmail": "ops@campus-couriers.example" },
        "dispatchDate": "2026-11-21",
        "parcels": [
            { "tariffCode": "TRF-1", "weightKg": 2.5 },
            { "tariffCode": "TRF-999", "weightKg": 1.0 }
        ]
    }
    ))
    posts.append(time.time() - t1)

    t1 = time.time()
    r = requests.post(f"{base}/carriers/ierhjgoierjgerg/shipments", headers={"Content-Type" : "application/json"})
    queries.append(time.time() - t1)

    # t1 = time.time()
    # r = requests.get(f"{base}", headers={"Content-Type" : "application/json"}, data=json.dumps({
    #     "minPrice" : i//10,
    #     "maxPrice" : i+200
    # }))
    # attr.append(time.time() - t1)

if not os.path.exists("./testResults/performance"):
    os.mkdir("./testResults/performance")

plt.plot([ 1000*x for x in posts ])
plt.title(f"Average POST time for implementation = {(round(sum(posts)/len(posts), 3))*1000}ms")
plt.xlabel("Number of items in repository")
plt.ylabel("Time (ms) for request to return to client")
plt.savefig("./testResults/performance/POST.jpg")
plt.close()

plt.plot([ 1000*x for x in queries ])
plt.title(f"Average QUERY search time for implementation = {(round(sum(queries)/len(queries), 3))*1000}ms")
plt.xlabel("Number of items in repository")
plt.ylabel("Time (ms) for request to return to client")
plt.savefig("./testResults/performance/QUERY.jpg")
plt.close()

# plt.plot([ 1000*x for x in attr ])
# plt.title(f"Average price attribute search time for implementation B = {(round(sum(queries)/len(attr), 3))*1000}ms")
# plt.xlabel("Number of items in catalogue")
# plt.ylabel("Time (ms) for request to return to client")
# plt.savefig("./ilpcw3/ATTR-B.jpg")
