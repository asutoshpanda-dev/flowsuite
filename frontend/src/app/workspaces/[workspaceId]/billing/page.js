"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { api, clearTokens } from "@/lib/api";

const PLANS = ["FREE", "PRO", "BUSINESS"];

const errorMessages = {
    402: "The member limit for this plan has been reached.",
    403: "Only the Owner can change the plan.",
    404: "This workspace doesn't exist, or you're not a member of it.",
    409: "This plan doesn't fit the workspace yet. The workspace has more members or projects than the plan allows. Remove some first.",
};

function BillingContent() {
    const { workspaceId } = useParams();
    const router = useRouter();
    const base = `/api/workspaces/${workspaceId}`;

    const [me, setMe] = useState(null);
    const [members, setMembers] = useState([]);
    const [subscription, setSubscription] = useState(null);
    const [error, setError] = useState("");
    const [working, setWorking] = useState(false);

    const myRole = members.find((m) => m.userId === me?.id)?.role;
    const isOwner = myRole === "OWNER";

    useEffect(() => {
        Promise.all([
            api("/api/me", { auth: true }),
            api(`${base}/members`, { auth: true }),
            api(`${base}/subscription`, { auth: true }),
        ])
            .then(([user, memberList, sub]) => {
                setMe(user);
                setMembers(memberList);
                setSubscription(sub);
            })
            .catch((err) => {
                if (err.status === 404) {
                    setError(errorMessages[404]);
                } else {
                    clearTokens();
                    router.replace("/login");
                }
            });
    }, [base, router]);

    async function runAction(action) {
        setError("");
        setWorking(true);
        try {
            setSubscription(await action());
        } catch (err) {
            setError(errorMessages[err.status] || "Something went wrong. Please try again.");
        } finally {
            setWorking(false);
        }
    }

    function changePlan(plan) {
        if (!window.confirm(`Switch to ${plan}? This is a simulated checkout, so no payment is taken.`)) return;
        runAction(() => api(`${base}/subscription/plan`, { method: "PUT", body: { plan }, auth: true }));
    }

    function cancelPlan() {
        if (!window.confirm("Cancel and move back to the FREE plan?")) return;
        runAction(() => api(`${base}/subscription/cancel`, { method: "POST", auth: true }));
    }

    if (!subscription || !me) {
        return (
            <main className="mx-auto max-w-2xl p-6">
                {error ? <p className="text-red-600">{error}</p> : "Loading..."}
                <Link href="/dashboard" className="mt-4 block underline">
                    Back to dashboard
                </Link>
            </main>
        );
    }

    const memberPercent = Math.min(100, Math.round((subscription.memberCount / subscription.maxMembers) * 100));

    return (
        <main className="mx-auto max-w-2xl p-6">
            <Link href="/dashboard" className="text-sm underline">
                Back to dashboard
            </Link>
            <h1 className="mt-4 text-2xl font-semibold">Plan and usage</h1>
            {error && <p className="mt-4 text-sm text-red-600">{error}</p>}

            <section className="mt-6 rounded border p-4">
                <p className="text-sm text-gray-600">Current plan</p>
                <p className="text-xl font-semibold">
                    {subscription.planName}{" "}
                    <span className="text-sm font-normal text-gray-500">({subscription.status})</span>
                </p>
            </section>

            <section className="mt-6">
                <h2 className="text-lg font-semibold">Usage</h2>
                <p className="mt-3 text-sm">
                    Members: {subscription.memberCount} of {subscription.maxMembers}
                </p>
                <div className="mt-1 h-2 w-full rounded bg-gray-200">
                    <div className="h-2 rounded bg-black" style={{ width: `${memberPercent}%` }} />
                </div>
                <p className="mt-3 text-sm">
                    Projects: limit {subscription.maxProjects} (project tracking arrives in Phase 4)
                </p>
            </section>

            <section className="mt-8">
                <h2 className="text-lg font-semibold">Plans</h2>
                <p className="mt-1 text-sm text-gray-600">Checkout is simulated. No payment is taken.</p>
                {!isOwner && <p className="mt-2 text-sm text-gray-600">Only the Owner can change the plan.</p>}

                <ul className="mt-3 flex flex-col gap-2">
                    {PLANS.map((plan) => (
                        <li key={plan} className="flex items-center justify-between rounded border p-3">
                            <span>
                                {plan}
                                {plan === subscription.planName && " (current)"}
                            </span>
                            {isOwner && plan !== subscription.planName && (
                                <button
                                    onClick={() => changePlan(plan)}
                                    disabled={working}
                                    className="rounded bg-black px-3 py-1 text-white disabled:opacity-50"
                                >
                                    Switch to {plan}
                                </button>
                            )}
                        </li>
                    ))}
                </ul>

                {isOwner && subscription.planName !== "FREE" && (
                    <button
                        onClick={cancelPlan}
                        disabled={working}
                        className="mt-4 rounded border px-3 py-2 text-red-600 disabled:opacity-50"
                    >
                        Cancel plan
                    </button>
                )}
            </section>
        </main>
    );
}

export default function BillingPage() {
    return (
        <Suspense fallback={<main className="p-6">Loading...</main>}>
            <BillingContent />
        </Suspense>
    );
}