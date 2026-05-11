import http from 'k6/http';
import { check, sleep } from 'k6';

const baseUrl = __ENV.BASE_URL || 'http://host.docker.internal:8081';
const users = Number(__ENV.USERS || 1000);

export const options = {
    scenarios: {
        links: {
            executor: 'ramping-vus',
            stages: [
                { duration: '1m', target: Number(__ENV.VUS || 16) },
                { duration: __ENV.DURATION || '5m', target: Number(__ENV.VUS || 16) },
                { duration: '30s', target: 0 },
            ],
        },
    },
    thresholds: {
        http_req_failed: ['rate<0.05'],
    },
};

export default function () {
    const chatId = ((__VU + __ITER) % users) + 1;

    for (let i = 0; i < 100; i += 1) {
        const response = http.get(`${baseUrl}/links`, {
            headers: { 'Tg-Chat-Id': String(chatId) },
            tags: { endpoint: 'GET /links' },
        });

        check(response, {
            'GET /links status is 200': (res) => res.status === 200,
        });
    }

    const link = `https://github.com/spring-projects/spring-framework/pull/${chatId}-${__ITER}`;

    const addResponse = http.post(
        `${baseUrl}/links`,
        JSON.stringify({
            link,
            tags: ['load'],
            filters: [],
        }),
        {
            headers: {
                'Content-Type': 'application/json',
                'Tg-Chat-Id': String(chatId),
            },
            tags: { endpoint: 'POST /links' },
        },
    );

    check(addResponse, {
        'POST /links status is 200 or 409': (res) => res.status === 200 || res.status === 409,
    });

    const deleteResponse = http.del(
        `${baseUrl}/links`,
        JSON.stringify({ link }),
        {
            headers: {
                'Content-Type': 'application/json',
                'Tg-Chat-Id': String(chatId),
            },
            tags: { endpoint: 'DELETE /links' },
        },
    );

    check(deleteResponse, {
        'DELETE /links status is 200 or 404': (res) => res.status === 200 || res.status === 404,
    });

    sleep(1);
}
